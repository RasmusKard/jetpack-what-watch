import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { colorKt, colorKtPath, materialRoles, seed } from './scheme.mjs';

const pick = (color, names) => Object.fromEntries(names.map((name) => [name, color(name)]));

test('matches a Material Theme Builder export for seed #B33B15', () => {
  const names = ['primary', 'onPrimary', 'surface', 'surfaceContainer'];
  assert.deepEqual(pick(materialRoles('#B33B15', false), names), {
    primary: '#8F4C38',
    onPrimary: '#FFFFFF',
    surface: '#FFF8F6',
    surfaceContainer: '#FCEAE5',
  });
  assert.deepEqual(pick(materialRoles('#B33B15', true), names), {
    primary: '#FFB5A0',
    onPrimary: '#561F0F',
    surface: '#1A110F',
    surfaceContainer: '#271D1B',
  });
});

test('Color.kt is the generated file; change it with `npm run generate`', () => {
  assert.equal(readFileSync(colorKtPath, 'utf8'), colorKt());
});

test('rejects a name that is not a colour role', () => {
  assert.throws(() => materialRoles(seed, true)('outlin'), /Not a Material colour role/);
});
