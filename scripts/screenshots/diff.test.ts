import assert from 'node:assert/strict';
import { test } from 'node:test';
import { MARKER, comment, readShots, type Shot } from './diff.ts';

const OUT = '/repo/app/build/outputs/roborazzi';

await test('readShots names each shot by its path and picks the image to show for its type', () => {
  const shots = readShots(
    {
      results: [
        { type: 'unchanged', golden_file_path: `${OUT}/filters/default.png` },
        {
          type: 'changed',
          golden_file_path: `${OUT}/result/usual.png`,
          compare_file_path: `${OUT}/result/usual_compare.png`,
          actual_file_path: `${OUT}/result/usual_actual.png`,
        },
        {
          type: 'added',
          golden_file_path: `${OUT}/trailer/paused.png`,
          compare_file_path: `${OUT}/trailer/paused_compare.png`,
          actual_file_path: `${OUT}/trailer/paused_actual.png`,
        },
      ],
    },
    OUT,
  );

  assert.deepEqual(shots, [
    { name: 'filters/default', type: 'unchanged', image: 'filters/default.png' },
    { name: 'result/usual', type: 'changed', image: 'result/usual_compare.png' },
    { name: 'trailer/paused', type: 'added', image: 'trailer/paused_actual.png' },
  ]);
});

await test('comment shows changed and added shots, lists removed ones and counts the rest', () => {
  const { body, attachments } = comment(
    [
      { name: 'filters/default', type: 'unchanged', image: 'filters/default.png' },
      { name: 'result/usual', type: 'changed', image: 'result/usual_compare.png' },
      { name: 'trailer/paused', type: 'added', image: 'trailer/paused_actual.png' },
    ],
    ['specimen/old'],
    'aaaaaaa111',
    'bbbbbbb222',
  );

  assert.deepEqual(attachments, ['result/usual_compare.png', 'trailer/paused_actual.png']);
  assert.ok(body.startsWith(MARKER));
  assert.match(body, /1 changed, 1 added, 1 removed, 1 unchanged/);
  assert.match(body, /`aaaaaaa` → `bbbbbbb`/);
  assert.match(body, /!\[result\/usual\]\(\.\/result\/usual_compare\.png\)/);
  assert.match(body, /#### Removed\n\n- `specimen\/old`/);
  assert.doesNotMatch(body, /filters\/default/);
});

await test('comment attaches at most 50 images and lists the rest by name', () => {
  const shots: Shot[] = Array.from({ length: 52 }, (_, i) => ({ name: `s/${String(i).padStart(2, '0')}`, type: 'changed', image: `s/${i}_compare.png` }));

  const { body, attachments } = comment(shots, [], 'a', 'b');

  assert.equal(attachments.length, 50);
  assert.match(body, /- `s\/51` \(past the 50-image limit\)/);
});

await test('comment says so when nothing changed', () => {
  const { body, attachments } = comment([{ name: 'a/b', type: 'unchanged', image: 'a/b.png' }], [], 'a', 'b');

  assert.deepEqual(attachments, []);
  assert.match(body, /0 changed, 0 added, 0 removed, 1 unchanged/);
});
