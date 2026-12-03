import assert from 'node:assert/strict';
import { type ChildProcess, spawn, spawnSync } from 'node:child_process';
import { once } from 'node:events';
import { existsSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { type TestContext, test } from 'node:test';
import { setTimeout as sleep } from 'node:timers/promises';
import { type Device, LEASE_LOST, Pool, PoolError, SLOTS, type Slot } from './pool.ts';

const SERIALS = ['emulator-5580', 'emulator-5582'];
const LIMIT = { timeout: 30_000 };
const POOL = new URL('pool.ts', import.meta.url).href;
const EMULATOR =
  'process.on("SIGTERM", () => setTimeout(() => process.exit(), 500)); setTimeout(() => {}, 60000); console.log("ready");';

async function startFakeEmulator(slot: Slot, code = EMULATOR) {
  const emulator = spawn(process.execPath, ['-e', code, '--', '-port', String(slot.port)], {
    detached: true,
    stdio: ['ignore', 'pipe', 'ignore'],
  });
  await once(emulator.stdout!, 'data');
  return emulator;
}

const STUBBED = `
import { spawn } from 'node:child_process';
import { main, Pool, PoolError } from ${JSON.stringify(POOL)};
const device = {
  devices: async () => new Map(),
  startEmulator: async (slot) => {
    const emulator = spawn(process.execPath, ['-e', ${JSON.stringify(EMULATOR)}, '--', '-port', String(slot.port)], { detached: true, stdio: 'ignore' });
    emulator.unref();
    return emulator.pid;
  },
  bootCompleted: async () => true,
  uninstallApp: async () => {},
};
const [directory, ...rest] = process.argv.slice(1);
`;

const CONTENDER = `${STUBBED}
await new Promise((resolve) => setTimeout(resolve, Math.max(0, Number(rest[0]) - Date.now())));
try {
  const { slot } = await new Pool(directory, { device }).acquire(600, 0, 'contender');
  console.log(slot.serial);
} catch (error) {
  if (!(error instanceof PoolError)) throw error;
  process.exitCode = 1;
}
`;

const RUNNER = `${STUBBED}
process.exitCode = await main(['run', '--wait', '0', '--', ...rest], async () => new Pool(directory, { device }));
`;

const HOLDER = `
import { DatabaseSync } from 'node:sqlite';
const database = new DatabaseSync(process.argv[1]);
database.prepare('SELECT count(*) FROM leases').get();
database.exec('BEGIN IMMEDIATE');
database.prepare("INSERT INTO leases VALUES (0, 'killed', 'killed', 1e12)").run();
console.log('holding');
setTimeout(() => {}, 60000);
`;

const node = (code: string, args: string[], options = {}) =>
  spawn(process.execPath, ['--input-type=module', '-e', code, '--', ...args], options);

function gone(pid: number | string): boolean {
  const state = spawnSync('ps', ['-p', String(pid), '-o', 'stat='], { encoding: 'utf8' }).stdout.trim();
  return !state || state.startsWith('Z');
}

async function eventually(condition: () => boolean, seconds = 10): Promise<boolean> {
  const deadline = performance.now() + seconds * 1000;
  while (!condition()) {
    if (performance.now() >= deadline) return false;
    await sleep(50);
  }
  return true;
}

async function exited(child: ChildProcess) {
  if (child.exitCode === null && child.signalCode === null) await once(child, 'exit');
}

function fakePool(t: TestContext) {
  const directory = mkdtempSync(join(tmpdir(), 'pool-'));
  const devices = new Map<string, string>();
  const installed = new Set(SERIALS);
  const started: ChildProcess[] = [];
  const device: Device = {
    devices: async () => new Map(devices),
    startEmulator: async (slot) => {
      const emulator = await startFakeEmulator(slot);
      started.push(emulator);
      devices.set(slot.serial, 'device');
      return emulator.pid!;
    },
    bootCompleted: async (serial) => devices.get(serial) === 'device',
    uninstallApp: async (serial) => {
      installed.delete(serial);
    },
  };
  const pool = new Pool(directory, { device, poll: 0.05, bootTimeout: 30 });
  t.after(async () => {
    for (const slot of SLOTS) {
      const pid = await pool.emulator(slot);
      if (pid !== undefined) process.kill(pid, 'SIGKILL');
    }
    for (const emulator of started) {
      emulator.kill('SIGKILL');
      await exited(emulator);
    }
    rmSync(directory, { recursive: true, force: true });
  });
  const acquire = async (ttl = 600, wait = 0) => {
    const { slot, lease } = await pool.acquire(ttl, wait, 'test');
    return { serial: slot.serial, token: lease.token };
  };
  const allFree = async () => (await pool.status()).every((line) => line.endsWith('free'));
  return { directory, pool, device, devices, installed, started, acquire, allFree };
}

async function interruptABoot({ device, devices, acquire }: ReturnType<typeof fakePool>) {
  const bootCompleted = device.bootCompleted;
  device.bootCompleted = async () => {
    throw new Error('interrupted');
  };
  await assert.rejects(acquire(), { message: 'interrupted' });
  device.bootCompleted = bootCompleted;
  devices.clear();
}

await test('two acquires get different emulators and a third finds none free', LIMIT, async (t) => {
  const { acquire } = fakePool(t);
  const first = await acquire();
  const second = await acquire();
  assert.deepEqual([first.serial, second.serial].sort(), SERIALS);
  await assert.rejects(acquire(), PoolError);
});

await test('an expired lease is taken over and its old token cannot renew', LIMIT, async (t) => {
  const { pool, acquire } = fakePool(t);
  const old = await acquire(0.05);
  await sleep(100);
  const taken = await acquire();
  assert.equal(taken.serial, old.serial);
  assert.equal(pool.renew(old.token, 600), undefined);
  assert.notEqual(pool.renew(taken.token, 600), undefined);
});

await test('release frees the emulator only with its token', LIMIT, async (t) => {
  const { pool, acquire } = fakePool(t);
  const { serial, token } = await acquire();
  await acquire();
  assert.equal(pool.release('not-the-token'), false);
  await assert.rejects(acquire(), PoolError);
  assert.equal(pool.release(token), true);
  assert.equal((await acquire()).serial, serial);
});

await test('a running emulator is not booted again', LIMIT, async (t) => {
  const { pool, started, acquire } = fakePool(t);
  pool.release((await acquire()).token);
  assert.equal((await acquire()).serial, 'emulator-5580');
  assert.equal(started.length, 1);
});

await test('each lease starts without the app and a renew keeps it', LIMIT, async (t) => {
  const { pool, installed, acquire } = fakePool(t);
  const { serial, token } = await acquire();
  assert.equal(installed.has(serial), false);
  installed.add(serial);
  pool.renew(token, 600);
  assert.equal(installed.has(serial), true);
  pool.release(token);
  assert.equal((await acquire()).serial, serial);
  assert.equal(installed.has(serial), false);
});

await test('an emulator still booting that adb does not list yet is not started again', LIMIT, async (t) => {
  const pool = fakePool(t);
  await interruptABoot(pool);
  pool.device.bootCompleted = async () => true;
  assert.equal((await pool.acquire()).serial, 'emulator-5580');
  assert.equal(pool.started.length, 1);
});

await test('acquire fails with the log when the running emulator it waits on exits', LIMIT, async (t) => {
  const pool = fakePool(t);
  await interruptABoot(pool);
  pool.device.bootCompleted = async () => {
    writeFileSync(join(pool.directory, 'slot-0.log'), 'emulator crashed\n');
    pool.started[0].kill('SIGKILL');
    await exited(pool.started[0]);
    return false;
  };
  const began = performance.now();
  await assert.rejects(pool.acquire(), (error: Error) => error instanceof PoolError && error.message.includes('emulator crashed'));
  assert.ok(performance.now() - began < 10_000);
  assert.equal(pool.started.length, 1);
  assert.ok(await pool.allFree());
});

await test('a failed boot frees the emulator and shows the log', LIMIT, async (t) => {
  const { device, acquire, allFree } = fakePool(t);
  device.startEmulator = async (slot, log) => {
    writeFileSync(log, 'Another emulator instance is running. Please close it or run all emulators with -read-only flag.\n');
    const exits = spawn(process.execPath, ['-e', '', '--', '-port', String(slot.port)], { stdio: 'ignore' });
    await exited(exits);
    return exits.pid!;
  };
  await assert.rejects(acquire(), (error: Error) => error instanceof PoolError && error.message.includes('Another emulator instance is running'));
  assert.ok(await allFree());
});

await test('run gives the command the serial and its exit status and then frees the emulator', LIMIT, async (t) => {
  const { directory, pool, allFree } = fakePool(t);
  const seen = join(directory, 'serial.txt');
  for (const status of [0, 7]) {
    await t.test(String(status), async () => {
      const script = `require('node:fs').writeFileSync(${JSON.stringify(seen)}, process.env.ANDROID_SERIAL); process.exit(${status})`;
      assert.equal(await pool.run([process.execPath, '-e', script], 600, 0, 'test'), status);
      assert.equal(readFileSync(seen, 'utf8'), 'emulator-5580');
      assert.ok(await allFree());
    });
  }
});

await test('run stops the command when its lease is lost', LIMIT, async (t) => {
  const { directory, pool } = fakePool(t);
  const started = join(directory, 'started');
  const errors = t.mock.method(console, 'error', () => {});
  const takeTheLeaseAway = (async () => {
    await eventually(() => existsSync(started));
    pool.release(pool.lease(SLOTS[0])!.token);
  })();
  const began = performance.now();
  const command = `require('node:fs').writeFileSync(${JSON.stringify(started)}, ''); setTimeout(() => {}, 30000)`;
  const status = await pool.run([process.execPath, '-e', command], 0.3, 0, 'test');
  await takeTheLeaseAway;
  assert.equal(status, LEASE_LOST);
  assert.ok(performance.now() - began < 10_000);
  assert.ok(errors.mock.calls.some((call) => String(call.arguments[0]).includes('Lease lost')));
});

await test('run stops the command, frees the emulator and fails when a renewal throws', LIMIT, async (t) => {
  const { directory, pool, allFree } = fakePool(t);
  const started = join(directory, 'started');
  const breakRenewal = (async () => {
    await eventually(() => existsSync(started));
    t.mock.method(pool, 'renew', () => {
      throw new Error('database is locked');
    });
  })();
  const command = `require('node:fs').writeFileSync(${JSON.stringify(started)}, ''); setTimeout(() => {}, 30000)`;
  await assert.rejects(pool.run([process.execPath, '-e', command], 0.3, 0, 'test'), (error) => {
    assert.ok(error instanceof PoolError);
    assert.match(error.message, /could not renew the lease on emulator-5580 \(database is locked\)/);
    return true;
  });
  await breakRenewal;
  assert.ok(await allFree());
});

await test('run stopped by a signal frees the emulator and stops its command and its children', LIMIT, async (t) => {
  const { directory, allFree } = fakePool(t);
  const pids = join(directory, 'pids');
  for (const [name, number] of [['SIGTERM', 15], ['SIGHUP', 1], ['SIGINT', 2]] as const) {
    await t.test(name, async () => {
      rmSync(pids, { force: true });
      const command = ['sh', '-c', `sleep 60 & echo "$$ $!" > ${pids}.tmp; mv ${pids}.tmp ${pids}; wait`];
      const runner = node(RUNNER, [directory, ...command], { stdio: 'inherit' });
      t.after(() => runner.kill('SIGKILL'));
      assert.ok(await eventually(() => existsSync(pids)));
      runner.kill(name);
      const [code] = (await once(runner, 'exit')) as [number | null];
      assert.equal(code, 128 + number);
      assert.ok(await allFree());
      for (const pid of readFileSync(pids, 'utf8').split(' ')) {
        assert.ok(await eventually(() => gone(pid.trim())), `process ${pid} is still running`);
      }
    });
  }
});

await test('stop stops only emulators that nobody holds and reports each once it has exited', LIMIT, async (t) => {
  const { pool, started, acquire } = fakePool(t);
  await acquire();
  pool.release((await acquire()).token);
  const [held, free] = started;
  const stopped = [];
  for await (const serial of pool.stop()) stopped.push([serial, gone(free.pid!)]);
  assert.deepEqual(stopped, [['emulator-5582', true]]);
  assert.equal(gone(held.pid!), false);
});

await test('stop leaves running a helper the emulator started for every emulator', LIMIT, async (t) => {
  const { directory, pool, device, started, devices, acquire } = fakePool(t);
  const helperPid = join(directory, 'helper.pid');
  const withHelper = `
    const { spawn } = require('node:child_process');
    const helper = spawn(process.execPath, ['-e', 'setTimeout(() => {}, 60000)'], { stdio: 'ignore' });
    require('node:fs').writeFileSync(${JSON.stringify(helperPid)}, String(helper.pid));
    ${EMULATOR}`;
  device.startEmulator = async (slot) => {
    const emulator = await startFakeEmulator(slot, withHelper);
    started.push(emulator);
    devices.set(slot.serial, 'device');
    return emulator.pid!;
  };
  const { token } = await acquire();
  assert.ok(await eventually(() => existsSync(helperPid) && readFileSync(helperPid, 'utf8') !== ''));
  const helper = Number(readFileSync(helperPid, 'utf8'));
  t.after(() => {
    if (!gone(helper)) process.kill(helper, 'SIGKILL');
  });
  pool.release(token);
  const stopped = [];
  for await (const serial of pool.stop()) stopped.push(serial);
  assert.deepEqual(stopped, ['emulator-5580']);
  assert.equal(gone(helper), false, 'stop also stopped the emulator helper');
});

await test('stop keeps the slot leased until its emulator has exited', LIMIT, async (t) => {
  const { pool, acquire } = fakePool(t);
  pool.release((await acquire()).token);
  const stopping = (async () => {
    const stopped = [];
    for await (const serial of pool.stop()) stopped.push(serial);
    return stopped;
  })();
  assert.ok(await eventually(() => pool.lease(SLOTS[0]) !== undefined));
  assert.equal(pool.lease(SLOTS[0])!.holder, 'pool.ts stop');
  assert.equal((await acquire()).serial, 'emulator-5582');
  assert.deepEqual(await stopping, ['emulator-5580']);
  assert.equal(pool.lease(SLOTS[0]), undefined);
});

await test('processes acquiring at once get distinct emulators or fail', LIMIT, async (t) => {
  const { directory } = fakePool(t);
  const start = String(Date.now() + 1000);
  const contenders = Array.from({ length: 6 }, () => node(CONTENDER, [directory, start], { stdio: ['ignore', 'pipe', 'inherit'] }));
  const serials = await Promise.all(
    contenders.map(async (contender) => {
      let out = '';
      contender.stdout!.setEncoding('utf8').on('data', (chunk: string) => (out += chunk));
      await once(contender, 'close');
      return out.trim();
    }),
  );
  assert.deepEqual(serials.filter(Boolean).sort(), SERIALS);
});

await test('a holder killed inside a write transaction does not wedge the pool', LIMIT, async (t) => {
  const { directory, acquire } = fakePool(t);
  const holder = node(HOLDER, [join(directory, 'leases.sqlite')], { stdio: ['ignore', 'pipe', 'inherit'] });
  await once(holder.stdout!, 'data');
  holder.kill('SIGKILL');
  await exited(holder);
  const began = performance.now();
  assert.equal((await acquire()).serial, 'emulator-5580');
  assert.ok(performance.now() - began < 5000);
});
