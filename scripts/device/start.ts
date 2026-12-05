#!/usr/bin/env node
import { execFileSync, spawn, spawnSync } from 'node:child_process';
import { createInterface } from 'node:readline';
import { setTimeout as sleep } from 'node:timers/promises';
import { SLOTS } from './pool.ts';

const PACKAGE = 'com.rasmuskard.whatwatch';
const FIRST_PORT = 5554;
const BOOT_TIMEOUT_MS = 300_000;

export type Device = { serial: string; name: string };
export type Target = { label: string } & ({ serial: string } | { avd: string });

async function main(): Promise<void> {
  const devices = connectedDevices();
  const targets = listTargets(devices, availableAvds());
  if (targets.length === 0) throw new Error('No device connected and no emulator found (emulator -list-avds)');
  const target = targets.length === 1 ? targets[0] : await choose(targets);
  const serial = 'serial' in target ? target.serial : await boot(target.avd, freePort(devices.map((device) => device.serial)));
  run('./gradlew', ['installDebug'], serial);
  run('adb', ['-s', serial, 'shell', 'monkey', '-p', PACKAGE, '-c', 'android.intent.category.LEANBACK_LAUNCHER', '1'], serial);
}

/** Lists running devices first, then AVDs that none of them runs. */
export function listTargets(devices: Device[], avds: string[]): Target[] {
  const running = new Set(devices.map((device) => device.name));
  return [
    ...devices.map((device) => ({ label: `${device.name} (${device.serial}, running)`, serial: device.serial })),
    ...avds.filter((avd) => !running.has(avd)).map((avd) => ({ label: `${avd} (boot emulator)`, avd })),
  ];
}

/** Returns the lowest emulator console port below the pool's that no listed serial uses. */
export function freePort(serials: string[]): number {
  for (let port = FIRST_PORT; port < SLOTS[0].port; port += 2) {
    if (!serials.includes(`emulator-${port}`)) return port;
  }
  throw new Error(`No free emulator port between ${FIRST_PORT} and ${SLOTS[0].port}`);
}

/** Parses `adb devices -l`, keeping devices ready for use. */
export function parseDevices(output: string): { serial: string; model: string }[] {
  return output
    .split('\n')
    .slice(1)
    .map((line) => line.trim().split(/\s+/))
    .filter(([, state]) => state === 'device')
    .map(([serial, , ...props]) => ({
      serial,
      model: props.find((prop) => prop.startsWith('model:'))?.slice('model:'.length) ?? serial,
    }));
}

function connectedDevices(): Device[] {
  const pool = new Set(SLOTS.map((slot) => slot.serial));
  return parseDevices(execFileSync('adb', ['devices', '-l'], { encoding: 'utf8' }))
    .filter(({ serial }) => !pool.has(serial))
    .map(({ serial, model }) => ({ serial, name: serial.startsWith('emulator-') ? (avdName(serial) ?? model) : model }));
}

function avdName(serial: string): string | undefined {
  const result = spawnSync('adb', ['-s', serial, 'emu', 'avd', 'name'], { encoding: 'utf8' });
  return result.status === 0 ? result.stdout.split(/\r?\n/)[0] || undefined : undefined;
}

function availableAvds(): string[] {
  return execFileSync('emulator', ['-list-avds'], { encoding: 'utf8' })
    .split('\n')
    .map((line) => line.trim())
    .filter((line) => line && !line.startsWith('INFO'));
}

async function choose(targets: Target[]): Promise<Target> {
  targets.forEach((target, index) => console.log(`${index + 1}) ${target.label}`));
  const prompt = createInterface({ input: process.stdin, output: process.stdout });
  prompt.setPrompt(`Device [1-${targets.length}]: `);
  prompt.prompt();
  for await (const line of prompt) {
    const answer = Number(line);
    if (Number.isInteger(answer) && answer >= 1 && answer <= targets.length) return targets[answer - 1];
    prompt.prompt();
  }
  throw new Error('No device chosen');
}

/** Starts the AVD read-only, so the device pool can still boot its own copy, and waits for it to finish booting. */
async function boot(avd: string, port: number): Promise<string> {
  const serial = `emulator-${port}`;
  console.log(`Booting ${avd} as ${serial}`);
  const emulator = spawn('emulator', ['-avd', avd, '-port', String(port), '-read-only', '-no-snapshot-save'], {
    detached: true,
    stdio: 'ignore',
  });
  emulator.unref();
  const deadline = Date.now() + BOOT_TIMEOUT_MS;
  while (Date.now() < deadline) {
    if (emulator.exitCode !== null) throw new Error(`emulator exited with status ${emulator.exitCode}`);
    const booted = spawnSync('adb', ['-s', serial, 'shell', 'getprop', 'sys.boot_completed'], { encoding: 'utf8' });
    if (booted.stdout?.trim() === '1') return serial;
    await sleep(2000);
  }
  throw new Error(`${avd} did not finish booting within ${BOOT_TIMEOUT_MS / 1000} seconds`);
}

function run(command: string, args: string[], serial: string): void {
  const result = spawnSync(command, args, { stdio: 'inherit', env: { ...process.env, ANDROID_SERIAL: serial } });
  if (result.status !== 0) throw new Error(`${command} ${args.join(' ')} failed with exit status ${result.status}`);
}

if (import.meta.main) {
  try {
    await main();
  } catch (error) {
    console.error(`start.ts: ${(error as Error).message}`);
    process.exitCode = 1;
  }
}
