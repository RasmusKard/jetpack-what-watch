#!/usr/bin/env node
import { spawnSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { parseArgs as parseOptions } from 'node:util';

const specimen = 'com.rasmuskard.whatwatch/.ui.specimen.ThemeSpecimenActivity';
const keycodes = { up: 19, down: 20, left: 21, right: 22, center: 23, back: 4 };
const repo = fileURLToPath(new URL('../..', import.meta.url));

const usage = 'usage: presses.ts [-h] [--activity ACTIVITY] [--out OUT] [presses ...]';
const help = `${usage}

Press remote keys on the emulator that ANDROID_SERIAL names and capture what the viewer sees.

Borrow the emulator from the device pool, which sets ANDROID_SERIAL:

  python3 -I scripts/device/pool.py run -- node scripts/review/presses.ts right center

Installs and starts the debug build, then saves a screenshot and the layout tree
before the first press and after each press, and prints the focused element at
each step. The output folder holds NN-<press>.png, NN-<press>.json and steps.txt,
where step 00 is before the first press.

A press followed by a colon and a number holds the key for that many milliseconds:
up:2000 holds up for two seconds, and its step is named NN-up-2000ms.

positional arguments:
  presses              remote presses in order: ${Object.keys(keycodes).join(' ')}; add :<ms> to hold one, as in up:2000

options:
  -h, --help           show this help message and exit
  --activity ACTIVITY  component to start, as package/activity (default: the theme specimen)
  --out OUT            empty or new output folder (default: a new temporary folder)`;

type Key = keyof typeof keycodes;
type Press = { key: Key; holdMs?: string };
type Args = { presses: Press[]; activity: string; out?: string };

type LayoutNode = {
  class?: string;
  'resource-id'?: string;
  bounds?: string;
  text?: string;
  'content-desc'?: string;
  state?: string[];
  children?: LayoutNode[];
};
type LayoutWindow = { type?: string; focused?: boolean; content?: LayoutNode[] };
type FocusedElement = { class: string; 'resource-id': string; bounds: string; label: string };

export class UsageError extends Error {}
class CommandError extends Error {}

if (import.meta.main) {
  try {
    main(process.argv.slice(2));
  } catch (error) {
    if (error instanceof UsageError) {
      console.error(`${usage}\npresses.ts: error: ${error.message}`);
      process.exit(2);
    }
    if (!(error instanceof CommandError)) throw error;
    console.error(error.message);
    process.exit(1);
  }
}

function main(argv: string[]): void {
  if (argv.includes('-h') || argv.includes('--help')) {
    console.log(help);
    return;
  }
  const args = parseArgs(argv);
  const serial = process.env.ANDROID_SERIAL;
  if (!serial) {
    console.error(
      'ANDROID_SERIAL is not set. Borrow an emulator: python3 -I scripts/device/pool.py run -- node scripts/review/presses.ts ...',
    );
    process.exit(1);
  }
  const out = args.out ?? mkdtempSync(join(tmpdir(), 'presses-'));
  mkdirSync(out, { recursive: true });
  if (readdirSync(out).length) {
    console.error(`${out} is not empty`);
    process.exit(1);
  }

  run(['./gradlew', '--quiet', 'installDebug'], 'inherit');
  run(['adb', '-s', serial, 'shell', 'am', 'start', '-W', '-n', args.activity]);

  const lines: string[] = [];
  for (const [index, step] of stepNames(args.presses).entries()) {
    if (index) run(keyCommand(serial, args.presses[index - 1]));
    const layout = join(out, `${step}.json`);
    run(['android', 'layout', `--device=${serial}`, '-p', '-o', layout]);
    run(['android', 'screen', 'capture', `--device=${serial}`, '-o', join(out, `${step}.png`)]);
    const line = describe(step, focusedElement(JSON.parse(readFileSync(layout, 'utf8')) as LayoutWindow[]));
    lines.push(line);
    console.log(line);
  }
  writeFileSync(join(out, 'steps.txt'), `${lines.join('\n')}\n`);
  console.log(`Saved to ${out}`);
}

/** Parses the command line; throws {@link UsageError} for an unknown option or press, or a hold time that is not a whole number of milliseconds above 0. */
export function parseArgs(argv: string[]): Args {
  try {
    const { values, positionals } = parseOptions({
      args: argv,
      options: { activity: { type: 'string', default: specimen }, out: { type: 'string' } },
      allowPositionals: true,
    });
    return {
      presses: positionals.map(parsePress),
      activity: values.activity,
      out: values.out === undefined ? undefined : resolve(values.out),
    };
  } catch (error) {
    if ((error as NodeJS.ErrnoException).code?.startsWith('ERR_PARSE_ARGS_')) {
      throw new UsageError((error as Error).message);
    }
    throw error;
  }
}

function parsePress(text: string): Press {
  const [name, ...rest] = text.split(':');
  if (!Object.hasOwn(keycodes, name)) {
    throw new UsageError(`argument presses: unknown press '${name}', use one of: ${Object.keys(keycodes).join(' ')}`);
  }
  if (!rest.length) return { key: name as Key };
  const hold = rest.join(':');
  if (!/^\d+$/.test(hold) || !/[1-9]/.test(hold)) {
    throw new UsageError(
      `argument presses: hold time '${hold}' in '${text}' is not a whole number of milliseconds above 0`,
    );
  }
  return { key: name as Key, holdMs: hold };
}

export function stepNames(presses: Press[]): string[] {
  const names = ['start', ...presses.map(({ key, holdMs }) => (holdMs ? `${key}-${holdMs}ms` : key))];
  return names.map((name, index) => `${String(index).padStart(2, '0')}-${name}`);
}

export function keyCommand(serial: string, { key, holdMs }: Press): string[] {
  const code = String(keycodes[key]);
  if (holdMs) return ['adb', '-s', serial, 'shell', 'input', 'keyevent', '--duration', holdMs, code];
  return ['android', 'input', 'key', `--device=${serial}`, code];
}

/** Returns the element the remote moves: the on-screen keyboard's focus if it has one, else the focused window's. */
export function focusedElement(windows: LayoutWindow[]): FocusedElement | undefined {
  const keyboards = windows.filter((window) => window.type === 'INPUT_METHOD');
  const focusedWindows = windows.filter((window) => window.focused);
  for (const window of [...keyboards, ...focusedWindows]) {
    const node = deepestFocused(window);
    if (node) {
      return {
        class: node.class ?? '',
        'resource-id': node['resource-id'] ?? '',
        bounds: node.bounds ?? '',
        label: label(node),
      };
    }
  }
  return undefined;
}

function deepestFocused(window: LayoutWindow): LayoutNode | undefined {
  let deepest: LayoutNode | undefined;
  let deepestDepth = -1;
  const walk = (nodes: LayoutNode[], depth: number) => {
    for (const node of nodes) {
      if (node.state?.includes('FOCUSED') && depth > deepestDepth) [deepest, deepestDepth] = [node, depth];
      walk(node.children ?? [], depth + 1);
    }
  };
  walk(window.content ?? [], 0);
  return deepest;
}

function label(node: LayoutNode): string {
  return node.text || node['content-desc'] || (node.children ?? []).map(label).find(Boolean) || '';
}

export function describe(step: string, element: FocusedElement | undefined): string {
  if (!element) return `${step}: nothing has focus`;
  const quoted = element.label ? JSON.stringify(element.label) : '';
  const parts = [element.class, quoted, element['resource-id'], element.bounds];
  return `${step}: ${parts.filter(Boolean).join(' ')}`;
}

function run(command: string[], stdout: 'pipe' | 'inherit' = 'pipe'): string {
  const result = spawnSync(command[0], command.slice(1), {
    cwd: repo,
    stdio: ['inherit', stdout, 'inherit'],
    encoding: 'utf8',
  });
  if (result.error) throw result.error;
  if (result.status !== 0) {
    const status = result.status ?? result.signal;
    throw new CommandError(`${command.join(' ')} failed with exit status ${status}\n${result.stdout ?? ''}`.trimEnd());
  }
  return result.stdout ?? '';
}
