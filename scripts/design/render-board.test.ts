import assert from 'node:assert/strict';
import { test } from 'node:test';
import { standalone } from './render-board.ts';

await test('standalone drops the canvas runtime and its wrappers', () => {
  assert.equal(
    standalone('<head><script src="./support.js"></script></head><body><x-dc><helmet><style></style></helmet><div></div></x-dc></body>'),
    '<head></head><body><style></style><div></div></body>',
  );
});
