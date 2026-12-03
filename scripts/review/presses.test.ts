import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { join } from 'node:path';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import { UsageError, describe, focusedElement, keyCommand, parseArgs, stepNames } from './presses.ts';

const script = fileURLToPath(new URL('presses.ts', import.meta.url));

type Fields = Record<string, unknown>;
const node = (state: string[] = [], children: Fields[] = [], fields: Fields = {}) => ({ ...fields, state, children });
const window = (content: Fields[], focused = true) => ({ 'window-title': 'Settings', focused, content });

await test('parseArgs', async (t) => {
  await t.test('keeps the presses in order', () => {
    assert.deepEqual(parseArgs(['right', 'right', 'center', 'down']).presses, [
      { key: 'right' },
      { key: 'right' },
      { key: 'center' },
      { key: 'down' },
    ]);
  });

  await t.test('takes zero presses and the specimen by default', () => {
    assert.deepEqual(parseArgs([]), {
      presses: [],
      activity: 'com.rasmuskard.whatwatch/.ui.specimen.ThemeSpecimenActivity',
      out: undefined,
    });
  });

  await t.test('reads --activity, and --out relative to where it runs', () => {
    const args = parseArgs(['up', '--activity', 'com.android.tv.settings/.MainSettings', '--out', 'shots']);
    assert.equal(args.activity, 'com.android.tv.settings/.MainSettings');
    assert.equal(args.out, join(process.cwd(), 'shots'));
  });

  await t.test('rejects an unknown press', () => {
    assert.throws(() => parseArgs(['right', 'dpad_down']), (error) => error instanceof UsageError && /dpad_down/.test(error.message));
  });

  await t.test('keeps a hold time', () => {
    assert.deepEqual(parseArgs(['center', 'up:2000']).presses, [{ key: 'center' }, { key: 'up', holdMs: '2000' }]);
  });

  for (const bad of ['up:', 'up:0', 'up:1.5', 'up:-200', 'up:fast']) {
    await t.test(`rejects the hold time in ${bad}`, () => {
      assert.throws(() => parseArgs([bad]), (error) => error instanceof UsageError && error.message.includes(bad));
    });
  }
});

await test('a bad press exits 2 with usage, before needing an emulator', () => {
  const result = spawnSync(process.execPath, [script, 'right', 'dpad_down'], {
    encoding: 'utf8',
    env: { ...process.env, ANDROID_SERIAL: '' },
  });
  assert.equal(result.status, 2);
  assert.match(result.stderr, /^usage: presses\.ts /);
  assert.match(result.stderr, /unknown press 'dpad_down'/);
});

await test('keyCommand', async (t) => {
  await t.test('sends a press through the android CLI', () => {
    assert.deepEqual(keyCommand('emulator-5554', { key: 'down' }), [
      'android',
      'input',
      'key',
      '--device=emulator-5554',
      '20',
    ]);
  });

  await t.test('keeps the key down for a hold', () => {
    assert.deepEqual(keyCommand('emulator-5554', { key: 'up', holdMs: '2000' }), [
      'adb',
      '-s',
      'emulator-5554',
      'shell',
      'input',
      'keyevent',
      '--duration',
      '2000',
      '19',
    ]);
  });
});

await test('stepNames', async (t) => {
  const steps = (...presses: string[]) => stepNames(parseArgs(presses).presses);

  await t.test('step zero is before the first press', () => {
    assert.deepEqual(steps('right', 'down', 'back'), ['00-start', '01-right', '02-down', '03-back']);
  });

  await t.test('names a hold with its time', () => {
    assert.deepEqual(steps('center', 'up:2000'), ['00-start', '01-center', '02-up-2000ms']);
  });

  await t.test('no presses is one step', () => {
    assert.deepEqual(steps(), ['00-start']);
  });

  await t.test('numbers sort past nine', () => {
    const names = steps(...Array<string>(10).fill('up'));
    assert.equal(names.at(-1), '10-up');
    assert.deepEqual(names.toSorted(), names);
  });
});

await test('focusedElement', async (t) => {
  await t.test('names the focused node by its first text', () => {
    const row = node(
      ['FOCUSED'],
      [node([], [], { text: 'Network & Internet', 'resource-id': 'android:id/title' }), node([], [], { text: 'Ethernet connected' })],
      { class: 'android.widget.LinearLayout', bounds: '[1200,501][1920,630]' },
    );
    const layout = [window([node([], [node([], [], { text: 'General Settings' }), row])])];
    assert.deepEqual(focusedElement(layout), {
      class: 'android.widget.LinearLayout',
      'resource-id': '',
      bounds: '[1200,501][1920,630]',
      label: 'Network & Internet',
    });
  });

  await t.test('the deepest marked node wins', () => {
    const inner = node(['FOCUSED'], [], { text: 'Play', class: 'Button', 'resource-id': 'app:id/play' });
    const layout = [window([node(['FOCUSED'], [node([], [inner])], { text: 'Row' })])];
    assert.equal(focusedElement(layout)?.['resource-id'], 'app:id/play');
  });

  await t.test('its own content description is the label', () => {
    const layout = [window([node(['FOCUSED'], [node([], [], { text: 'child' })], { 'content-desc': 'Dismiss' })])];
    assert.equal(focusedElement(layout)?.label, 'Dismiss');
  });

  await t.test('only the focused window counts', () => {
    const layout = [
      window([node(['FOCUSED'], [], { text: 'Behind' })], false),
      window([node(['FOCUSED'], [], { text: 'Front' })]),
    ];
    assert.equal(focusedElement(layout)?.label, 'Front');
  });

  await t.test('the on-screen keyboard holds the remote focus', () => {
    const field = node(['FOCUSED'], [], { class: 'android.widget.EditText' });
    const key = node(['FOCUSED'], [], { 'content-desc': 'w' });
    const layout = [{ type: 'INPUT_METHOD', content: [node([], [key])] }, window([field])];
    assert.equal(focusedElement(layout)?.label, 'w');
  });

  await t.test('a keyboard without focus leaves it to the focused window', () => {
    const layout = [
      { type: 'INPUT_METHOD', content: [node([], [], { text: 'q' })] },
      window([node(['FOCUSED'], [], { text: 'Field' })]),
    ];
    assert.equal(focusedElement(layout)?.label, 'Field');
  });

  await t.test('nothing focused', () => {
    assert.equal(focusedElement([window([node([], [], { text: 'what.watch' })])]), undefined);
    assert.equal(focusedElement([window([node(['FOCUSED'], [], { text: 'Behind' })], false)]), undefined);
    assert.equal(focusedElement([]), undefined);
  });
});

await test('describe', async (t) => {
  await t.test('names the focused element', () => {
    const element = { class: 'android.widget.Button', 'resource-id': 'app:id/play', bounds: '[0,0][10,10]', label: 'Play' };
    assert.equal(describe('01-right', element), '01-right: android.widget.Button "Play" app:id/play [0,0][10,10]');
  });

  await t.test('leaves out an empty label', () => {
    const element = { class: 'android.widget.EditText', 'resource-id': 'identifierId', bounds: '[0,0][10,10]', label: '' };
    assert.equal(describe('04-center', element), '04-center: android.widget.EditText identifierId [0,0][10,10]');
  });

  await t.test('says when nothing has focus', () => {
    assert.equal(describe('00-start', undefined), '00-start: nothing has focus');
  });
});
