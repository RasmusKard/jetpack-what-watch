#!/usr/bin/env node
import { type ChildProcess, spawn } from 'node:child_process';
import { randomBytes } from 'node:crypto';
import { once } from 'node:events';
import { closeSync, mkdirSync, openSync, readFileSync, writeFileSync } from 'node:fs';
import { constants } from 'node:os';
import { join } from 'node:path';
import { DatabaseSync, type SQLOutputValue } from 'node:sqlite';
import { setTimeout as sleep } from 'node:timers/promises';
import { parseArgs } from 'node:util';

const AVD = 'tv-api36';
const PACKAGE = 'com.rasmuskard.whatwatch';
const SIZE = 2;
const BASE_PORT = 5580;
const BOOT_TIMEOUT = 300;
const POLL = 2;
const STOP_TTL = 60;
const BUSY_TIMEOUT_MS = 60_000;
export const LEASE_LOST = 3;

export type Slot = { index: number; port: number; serial: string };
export type Lease = { token: string; holder: string; expires: number };
export type Claim = { slot: Slot; lease: Lease };
type ChildExit = [code: number | null, signal: NodeJS.Signals | null];
type EarlyExit = { exit: number };

export const SLOTS: Slot[] = Array.from({ length: SIZE }, (_, index) => {
  const port = BASE_PORT + 2 * index;
  return { index, port, serial: `emulator-${port}` };
});

export type Device = {
  devices(): Promise<Map<string, string>>;
  /** Starts the slot's emulator in its own session, writing its output to log, and returns its pid. */
  startEmulator(slot: Slot, log: string): Promise<number>;
  bootCompleted(serial: string): Promise<boolean>;
  uninstallApp(serial: string): Promise<void>;
};

export class PoolError extends Error {}

const interruption = new AbortController();

export async function main(
  argv: string[],
  open = async () => new Pool(await stateDirectory()),
): Promise<number> {
  for (const name of ['SIGINT', 'SIGTERM', 'SIGHUP'] as const) {
    process.on(name, () => interruption.abort(128 + constants.signals[name]));
  }
  const args = parse(argv);
  if ('exit' in args) return args.exit;
  try {
    return await execute(await open(), args);
  } catch (error) {
    if (interruption.signal.aborted) return Number(interruption.signal.reason);
    if (!(error instanceof PoolError)) throw error;
    console.error(`pool.ts: ${error.message}`);
    return 1;
  }
}

async function execute(pool: Pool, args: Command): Promise<number> {
  switch (args.name) {
    case 'acquire': {
      const { slot, lease } = await pool.acquire(args.ttl, args.wait, args.holder);
      console.log(jsonLine({ serial: slot.serial, token: lease.token, expires: lease.expires }));
      return 0;
    }
    case 'renew': {
      const lease = pool.renew(args.token, args.ttl);
      if (lease === undefined) {
        console.error('Lease lost: no live lease has that token');
        return LEASE_LOST;
      }
      console.log(jsonLine({ expires: lease.expires }));
      return 0;
    }
    case 'release':
      if (pool.release(args.token)) return 0;
      console.error('No lease has that token');
      return LEASE_LOST;
    case 'run':
      return await pool.run(args.command, args.ttl, args.wait, args.holder);
    case 'status':
      console.log((await pool.status()).join('\n'));
      return 0;
    case 'stop':
      for await (const serial of pool.stop()) console.log(`Stopped ${serial}`);
      return 0;
  }
}

const jsonLine = (fields: Record<string, string | number>) =>
  `{${Object.entries(fields)
    .map(([key, value]) => `${JSON.stringify(key)}: ${JSON.stringify(value)}`)
    .join(', ')}}`;

type Command =
  | { name: 'acquire'; ttl: number; wait: number; holder: string }
  | { name: 'renew'; token: string; ttl: number }
  | { name: 'release'; token: string }
  | { name: 'run'; command: string[]; ttl: number; wait: number; holder: string }
  | { name: 'status' }
  | { name: 'stop' };

type Name = Command['name'];
type Option = 'ttl' | 'wait' | 'holder';

const USAGE = 'usage: pool.ts [-h] command ...';

const HELP = `${USAGE}

Lend tv-api36 emulators to one holder at a time.

The pool has a fixed number of slots, each a read-only tv-api36 emulator on its
own port. A lease gives one holder a slot until it expires, unless the holder
renews it first. The pool boots a slot's emulator on first use and leaves it
running after release, so the next holder starts at once. Leases are kept in
the git common directory, so every worktree of this repository shares them.

Exit status: 0 on success, 3 when a lease is lost (it expired and may belong to
someone else now), 1 on any other failure. run exits with its command's status.

positional arguments:
  command
    acquire   lease an emulator and print {"serial", "token", "expires"} as
              one JSON line
    renew     extend a lease from now
    release   hand a lease back; the emulator keeps running
    run       lease an emulator, run a command with ANDROID_SERIAL set to it
              while renewing the lease every ttl/3 seconds, then release it
    status    show each emulator, whether adb lists it, and who holds it
    stop      stop every running emulator that nobody holds

options:
  -h, --help  show this help message and exit`;

const LEASE_OPTIONS = `options:
  -h, --help       show this help message and exit
  --ttl TTL        seconds the lease lasts unless renewed (default: 600)
  --wait WAIT      seconds to wait for a free emulator (default: 600)
  --holder HOLDER  who holds the lease, shown by status (default: the current
                   folder)`;

const TOKEN = `positional arguments:
  token
`;

const COMMANDS: Record<Name, { usage: string; help: string; options: Option[]; positional?: 'token' | 'command' }> = {
  acquire: {
    usage: 'usage: pool.ts acquire [-h] [--ttl TTL] [--wait WAIT] [--holder HOLDER]',
    help: LEASE_OPTIONS,
    options: ['ttl', 'wait', 'holder'],
  },
  renew: {
    usage: 'usage: pool.ts renew [-h] [--ttl TTL] token',
    help: `${TOKEN}
options:
  -h, --help  show this help message and exit
  --ttl TTL   seconds the lease lasts from now (default: 600)`,
    options: ['ttl'],
    positional: 'token',
  },
  release: {
    usage: 'usage: pool.ts release [-h] token',
    help: `${TOKEN}
options:
  -h, --help  show this help message and exit`,
    options: [],
    positional: 'token',
  },
  run: {
    usage: 'usage: pool.ts run [options] -- command ...',
    help: `positional arguments:
  command          the command and its arguments

${LEASE_OPTIONS}`,
    options: ['ttl', 'wait', 'holder'],
    positional: 'command',
  },
  status: {
    usage: 'usage: pool.ts status [-h]',
    help: `options:
  -h, --help  show this help message and exit`,
    options: [],
  },
  stop: {
    usage: 'usage: pool.ts stop [-h]',
    help: `options:
  -h, --help  show this help message and exit`,
    options: [],
  },
};

function parse(argv: string[]): Command | EarlyExit {
  const [name, ...rest] = argv;
  if (name === '-h' || name === '--help') {
    console.log(HELP);
    return { exit: 0 };
  }
  if (name === undefined) return usageError(USAGE, 'pool.ts', 'the following arguments are required: command');
  if (!Object.hasOwn(COMMANDS, name)) {
    const choices = Object.keys(COMMANDS).map((choice) => `'${choice}'`).join(', ');
    return usageError(USAGE, 'pool.ts', `argument command: invalid choice: '${name}' (choose from ${choices})`);
  }
  return parseCommand(name as Name, rest);
}

function parseCommand(name: Name, args: string[]): Command | EarlyExit {
  const spec = COMMANDS[name];
  const fail = (message: string) => usageError(spec.usage, `pool.ts ${name}`, message);
  let values, positionals;
  try {
    ({ values, positionals } = parseArgs({
      args,
      allowPositionals: true,
      options: {
        help: { type: 'boolean', short: 'h' },
        ttl: { type: 'string' },
        wait: { type: 'string' },
        holder: { type: 'string' },
      },
    }));
  } catch (error) {
    return fail((error as Error).message);
  }
  if (values.help) {
    console.log(`${spec.usage}\n\n${spec.help}`);
    return { exit: 0 };
  }
  const unknown = (['ttl', 'wait', 'holder'] as const).find((option) => values[option] !== undefined && !spec.options.includes(option));
  if (unknown !== undefined) return fail(`unrecognized arguments: --${unknown}`);
  const extra = positionals.slice(spec.positional === undefined ? 0 : spec.positional === 'token' ? 1 : Infinity);
  if (extra.length > 0) return fail(`unrecognized arguments: ${extra.join(' ')}`);
  if (spec.positional !== undefined && positionals.length === 0) return fail(`the following arguments are required: ${spec.positional}`);
  const ttl = seconds(values.ttl);
  if (!(ttl > 0)) return fail(`argument --ttl: ${values.ttl} is not a number of seconds above 0`);
  const wait = seconds(values.wait);
  if (!(wait >= 0)) return fail(`argument --wait: ${values.wait} is not a number of seconds of 0 or more`);
  return command(name, { ttl, wait, holder: values.holder ?? process.cwd() }, positionals);
}

function command(name: Name, lease: { ttl: number; wait: number; holder: string }, positionals: string[]): Command {
  switch (name) {
    case 'acquire':
      return { name, ...lease };
    case 'renew':
      return { name, token: positionals[0], ttl: lease.ttl };
    case 'release':
      return { name, token: positionals[0] };
    case 'run':
      return { name, command: positionals, ...lease };
    case 'status':
    case 'stop':
      return { name };
  }
}

function usageError(usage: string, prog: string, message: string): EarlyExit {
  console.error(`${usage}\n${prog}: error: ${message}`);
  return { exit: 2 };
}

function seconds(text: string | undefined): number {
  if (text === undefined) return 600;
  return text.trim() === '' ? NaN : Number(text);
}

/** Leases on the pool's emulators, shared by every process that opens the same directory. */
export class Pool {
  readonly directory: string;
  #database: DatabaseSync;
  #device: Device;
  #poll: number;
  #bootTimeout: number;

  constructor(directory: string, { device = android, poll = POLL, bootTimeout = BOOT_TIMEOUT } = {}) {
    this.directory = directory;
    this.#device = device;
    this.#poll = poll;
    this.#bootTimeout = bootTimeout;
    mkdirSync(directory, { recursive: true });
    this.#database = new DatabaseSync(join(directory, 'leases.sqlite'), { timeout: BUSY_TIMEOUT_MS });
    this.#database.exec(
      'CREATE TABLE IF NOT EXISTS leases (slot INTEGER PRIMARY KEY, token TEXT NOT NULL UNIQUE, holder TEXT NOT NULL, expires REAL NOT NULL)',
    );
  }

  path(slot: Slot, suffix: 'log' | 'pid'): string {
    return join(this.directory, `slot-${slot.index}.${suffix}`);
  }

  /** Returns the slot's lease, or undefined if it has none or it has expired. */
  lease(slot: Slot): Lease | undefined {
    const row = this.#database.prepare('SELECT token, holder, expires FROM leases WHERE slot = ? AND expires > ?').get(slot.index, now());
    return row && toLease(row);
  }

  /**
   * Leases the first free slot, boots its emulator if it is not running, and uninstalls the app from it.
   * Waits up to `wait` seconds for a slot to come free. Throws PoolError when none does or the emulator
   * fails to boot; the lease is then released.
   */
  async acquire(ttl: number, wait: number, holder: string): Promise<Claim> {
    const deadline = now() + wait;
    let announced = false;
    let claimed;
    while ((claimed = this.#claim(SLOTS, Math.max(ttl, this.#bootTimeout + 60), holder)) === undefined) {
      if (now() >= deadline) throw new PoolError(`all ${SIZE} emulators are leased; pool.ts status shows who holds them`);
      if (!announced) {
        console.error(`Waiting for one of ${SIZE} emulators to come free`);
        announced = true;
      }
      await sleep(this.#poll * 1000, undefined, { signal: interruption.signal });
    }
    const { slot, lease } = claimed;
    try {
      await this.#boot(slot);
      await this.#device.uninstallApp(slot.serial);
    } catch (error) {
      this.release(lease.token);
      throw error;
    }
    const renewed = this.renew(lease.token, ttl);
    if (renewed === undefined) throw new PoolError(`the lease on ${slot.serial} expired while it booted`);
    return { slot, lease: renewed };
  }

  /** Extends the live lease that has this token by ttl seconds from now, or returns undefined if none has it. */
  renew(token: string, ttl: number): Lease | undefined {
    return this.#transaction(() => {
      const time = now();
      const row = this.#database
        .prepare('UPDATE leases SET expires = ? WHERE token = ? AND expires > ? RETURNING token, holder, expires')
        .get(time + ttl, token, time);
      return row && toLease(row);
    });
  }

  /** Deletes the lease that has this token and returns whether there was one. */
  release(token: string): boolean {
    return this.#transaction(() => this.#database.prepare('DELETE FROM leases WHERE token = ?').run(token).changes > 0);
  }

  /**
   * Runs command on a leased emulator named by ANDROID_SERIAL, renewing the lease every ttl/3 seconds until it exits.
   * Returns the command's exit status (128 + n when signal n killed it), or LEASE_LOST after stopping the command's
   * process group when a renewal fails. Throws PoolError after stopping it when a renewal throws. Releases the lease
   * in every case.
   */
  async run(command: string[], ttl: number, wait: number, holder: string): Promise<number> {
    const { slot, lease } = await this.acquire(ttl, wait, holder);
    let renewalFailure: { lost: true } | { error: unknown } | undefined;
    let status;
    try {
      const child = spawn(command[0], command.slice(1), {
        stdio: 'inherit',
        detached: true,
        env: { ...process.env, ANDROID_SERIAL: slot.serial },
      });
      const renewal = setInterval(() => {
        try {
          if (this.renew(lease.token, ttl) !== undefined) return;
          renewalFailure = { lost: true };
        } catch (error) {
          renewalFailure = { error };
        }
        clearInterval(renewal);
        stopGroup(child);
      }, (ttl / 3) * 1000);
      try {
        const [code, signal] = (await once(child, 'exit', { signal: interruption.signal })) as ChildExit;
        status = code ?? 128 + constants.signals[signal!];
      } finally {
        clearInterval(renewal);
        if (running(child)) {
          stopGroup(child);
          await once(child, 'exit');
        }
      }
    } finally {
      this.release(lease.token);
    }
    if (renewalFailure && 'error' in renewalFailure) {
      const reason = (renewalFailure.error as Error).message;
      throw new PoolError(`could not renew the lease on ${slot.serial} (${reason}); stopped ${command[0]}`, {
        cause: renewalFailure.error,
      });
    }
    if (renewalFailure) {
      console.error(`Lease lost on ${slot.serial}; stopped ${command[0]}`);
      return LEASE_LOST;
    }
    return status;
  }

  async status(): Promise<string[]> {
    const devices = await this.#device.devices();
    return SLOTS.map((slot) => {
      const lease = this.lease(slot);
      const held = lease ? `held by ${lease.holder}, ${Math.trunc(lease.expires - now())} s left` : 'free';
      return `${slot.serial}  ${devices.get(slot.serial) ?? 'not running'}  ${held}`;
    });
  }

  /** Stops each emulator that nobody holds, yielding its serial once its process has exited. */
  async *stop(): AsyncGenerator<string> {
    for (const slot of SLOTS) {
      if (await this.#stopUnleased(slot)) yield slot.serial;
    }
  }

  /** Returns the pid of the emulator the pool started for this slot, or undefined if it is not running. */
  async emulator(slot: Slot): Promise<number | undefined> {
    const pid = readOptional(this.path(slot, 'pid'));
    if (pid === undefined) return undefined;
    const { stdout } = await capture(['ps', '-p', pid.trim(), '-o', 'command=']);
    return ` ${stdout.trim()} `.includes(` -port ${slot.port} `) ? Number(pid) : undefined;
  }

  async #boot(slot: Slot): Promise<void> {
    const log = this.path(slot, 'log');
    if ((await this.emulator(slot)) === undefined) {
      writeFileSync(this.path(slot, 'pid'), String(await this.#device.startEmulator(slot, log)));
    }
    const deadline = now() + this.#bootTimeout;
    while (!(await this.#device.bootCompleted(slot.serial))) {
      if ((await this.emulator(slot)) === undefined) {
        throw new PoolError(`the emulator for ${slot.serial} exited. The end of ${log}:\n${tail(log)}`);
      }
      if (now() >= deadline) {
        throw new PoolError(`${slot.serial} did not finish booting in ${this.#bootTimeout} s. The end of ${log}:\n${tail(log)}`);
      }
      await sleep(this.#poll * 1000, undefined, { signal: interruption.signal });
    }
  }

  async #stopUnleased(slot: Slot): Promise<boolean> {
    const claimed = this.#claim([slot], STOP_TTL, 'pool.ts stop');
    if (claimed === undefined) return false;
    try {
      const pid = await this.emulator(slot);
      if (pid === undefined) return false;
      try {
        process.kill(pid, 'SIGTERM');
      } catch (error) {
        if ((error as NodeJS.ErrnoException).code !== 'ESRCH') throw error;
      }
      while ((await this.emulator(slot)) !== undefined) {
        await sleep(this.#poll * 1000, undefined, { signal: interruption.signal });
        this.renew(claimed.lease.token, STOP_TTL);
      }
      return true;
    } finally {
      this.release(claimed.lease.token);
    }
  }

  #claim(slots: Slot[], seconds: number, holder: string): Claim | undefined {
    return this.#transaction(() => {
      const time = now();
      const held = new Set(
        this.#database.prepare('SELECT slot FROM leases WHERE expires > ?').all(time).map((row) => Number(row.slot)),
      );
      const slot = slots.find((candidate) => !held.has(candidate.index));
      if (slot === undefined) return undefined;
      const lease = { token: randomBytes(16).toString('hex'), holder, expires: time + seconds };
      this.#database
        .prepare('INSERT OR REPLACE INTO leases (slot, token, holder, expires) VALUES (?, ?, ?, ?)')
        .run(slot.index, lease.token, lease.holder, lease.expires);
      return { slot, lease };
    });
  }

  #transaction<T>(work: () => T): T {
    this.#database.exec('BEGIN IMMEDIATE');
    try {
      const result = work();
      this.#database.exec('COMMIT');
      return result;
    } catch (error) {
      this.#database.exec('ROLLBACK');
      throw error;
    }
  }
}

const now = () => Date.now() / 1000;

function toLease(row: Record<string, SQLOutputValue>): Lease {
  return { token: String(row.token), holder: String(row.holder), expires: Number(row.expires) };
}

function running(child: ChildProcess): boolean {
  return child.pid !== undefined && child.exitCode === null && child.signalCode === null;
}

function stopGroup(child: ChildProcess): void {
  if (!running(child)) return;
  try {
    process.kill(-child.pid!, 'SIGTERM');
  } catch (error) {
    if ((error as NodeJS.ErrnoException).code !== 'ESRCH') throw error;
  }
}

const android: Device = {
  async devices() {
    const { stdout } = await checked(['adb', 'devices']);
    const lines = stdout.split('\n').slice(1).filter((line) => line.includes('\t'));
    return new Map(lines.map((line) => line.split('\t').slice(0, 2) as [string, string]));
  },

  async startEmulator(slot, log) {
    const args = ['-avd', AVD, '-port', String(slot.port), '-read-only', '-no-window', '-no-snapshot-save', '-no-audio', '-no-boot-anim'];
    const output = openSync(log, 'w');
    try {
      const emulator = spawn('emulator', args, { stdio: ['ignore', output, output], detached: true });
      emulator.unref();
      await once(emulator, 'spawn');
      return emulator.pid!;
    } finally {
      closeSync(output);
    }
  },

  async bootCompleted(serial) {
    const { stdout } = await capture(['adb', '-s', serial, 'shell', 'getprop', 'sys.boot_completed'], { stderr: 'ignore' });
    return stdout.trim() === '1';
  },

  async uninstallApp(serial) {
    await capture(['adb', '-s', serial, 'uninstall', PACKAGE], { stderr: 'ignore' });
    const { stdout } = await capture(['adb', '-s', serial, 'shell', 'pm', 'path', PACKAGE]);
    if (stdout.trim()) throw new PoolError(`could not uninstall ${PACKAGE} from ${serial}`);
  },
};

async function stateDirectory(): Promise<string> {
  const { stdout } = await checked(['git', 'rev-parse', '--path-format=absolute', '--git-common-dir'], { cwd: import.meta.dirname });
  return join(stdout.trim(), 'device-pool');
}

type CaptureOptions = { stderr?: 'inherit' | 'ignore'; cwd?: string };

/** Runs argv to completion and returns its exit status (-n when signal n killed it) and stdout. */
async function capture(argv: string[], { stderr = 'inherit', cwd }: CaptureOptions = {}) {
  const child = spawn(argv[0], argv.slice(1), { stdio: ['inherit', 'pipe', stderr], cwd, signal: interruption.signal });
  let stdout = '';
  child.stdout!.setEncoding('utf8').on('data', (chunk: string) => (stdout += chunk));
  const [code, signal] = (await once(child, 'close')) as ChildExit;
  return { status: code ?? -constants.signals[signal!], stdout };
}

async function checked(argv: string[], options?: CaptureOptions) {
  const result = await capture(argv, options);
  if (result.status !== 0) throw new PoolError(`${argv.join(' ')} failed with exit status ${result.status}`);
  return result;
}

function readOptional(path: string): string | undefined {
  try {
    return readFileSync(path, 'utf8');
  } catch (error) {
    if ((error as NodeJS.ErrnoException).code === 'ENOENT') return undefined;
    throw error;
  }
}

function tail(path: string, count = 20): string {
  const text = readOptional(path);
  if (text === undefined) return '(no log)';
  const lines = text.split(/\r\n|[\n\r]/);
  if (lines.at(-1) === '') lines.pop();
  return lines.slice(-count).join('\n');
}

if (import.meta.main) process.exitCode = await main(process.argv.slice(2));
