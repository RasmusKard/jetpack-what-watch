import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { test } from 'node:test';
import { contrastRatio } from './contrast.ts';

const script = fileURLToPath(new URL('contrast.ts', import.meta.url));

await test('black on white is 21:1 either way round', () => {
  assert.equal(contrastRatio('000000', 'FFFFFF').toFixed(2), '21.00');
  assert.equal(contrastRatio('FFFFFF', '000000').toFixed(2), '21.00');
});

await test('a colour on itself is 1:1', () => {
  assert.equal(contrastRatio('777777', '777777'), 1);
});

await test('fully transparent text vanishes into its background', () => {
  assert.equal(contrastRatio('00FFFFFF', '123456'), 1);
});

await test('opaque alpha reads the same as no alpha, with # and 0x prefixes', () => {
  assert.equal(contrastRatio('#FF000000', '0xFFFFFF'), contrastRatio('000000', 'FFFFFF'));
});

await test('a translucent background is an error', () => {
  assert.throws(() => contrastRatio('000000', '80FFFFFF'), /80FFFFFF: background must be opaque/);
});

await test('prints one line per pair, and usage for an odd count', () => {
  const ok = spawnSync(process.execPath, [script, '#767676', '#FFFFFF', 'FFFFFF', '1B2333'], { encoding: 'utf8' });
  assert.equal(ok.status, 0);
  assert.equal(
    ok.stdout,
    '#767676 on #FFFFFF: 4.54:1  body 4.5:1 pass  large/focus 3:1 pass\n' +
      'FFFFFF on 1B2333: 15.73:1  body 4.5:1 pass  large/focus 3:1 pass\n',
  );
  const odd = spawnSync(process.execPath, [script, '000000'], { encoding: 'utf8' });
  assert.equal(odd.status, 1);
  assert.match(odd.stderr, /^Usage: node contrast\.ts TEXT BACKGROUND/m);
});
