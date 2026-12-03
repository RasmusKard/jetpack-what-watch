import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { colorKt, colorKtPath, materialRoles, seeds } from './scheme.ts';

const { Hct, argbFromHex } = await import('@material/material-color-utilities');

const pick = (color: (role: string) => string, names: string[]) =>
  Object.fromEntries(names.map((name) => [name, color(name)]));
const hue = (hex: string) => Hct.fromInt(argbFromHex(hex)).hue;

await test('matches a Material Theme Builder export for seed #B33B15', () => {
  const names = ['primary', 'onPrimary', 'surface', 'surfaceContainer'];
  assert.deepEqual(pick(materialRoles({ primary: '#B33B15' }, false), names), {
    primary: '#8F4C38',
    onPrimary: '#FFFFFF',
    surface: '#FFF8F6',
    surfaceContainer: '#FCEAE5',
  });
  assert.deepEqual(pick(materialRoles({ primary: '#B33B15' }, true), names), {
    primary: '#FFB5A0',
    onPrimary: '#561F0F',
    surface: '#1A110F',
    surfaceContainer: '#271D1B',
  });
});

await test('a neutral seed sets the background hue and leaves primary alone', () => {
  const primaryOnly = materialRoles({ primary: '#B33B15' }, true);
  const withNeutral = materialRoles({ primary: '#B33B15', neutral: '#1B2333' }, true);

  assert.equal(withNeutral('primary'), primaryOnly('primary'));
  assert.ok(
    Math.abs(hue(withNeutral('background')) - hue('#1B2333')) < 5,
    `background ${withNeutral('background')} is not the hue of #1B2333`,
  );
});

await test('Color.kt is the generated file; change it with `npm run theme`', () => {
  assert.equal(readFileSync(colorKtPath, 'utf8'), colorKt());
});

await test('rejects a name that is not a colour role', () => {
  assert.throws(() => materialRoles(seeds, true)('outlin'), /Not a Material colour role/);
});
