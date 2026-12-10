import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdtempSync, readFileSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { test } from 'node:test';
import { parseManifest, renderGallery } from './gallery.ts';

const script = fileURLToPath(new URL('gallery.ts', import.meta.url));
const template = '<title>{{title}}</title><nav>{{nav}}</nav>{{variants}}';
const manifest = {
  title: 'Buttons <A&B>',
  variants: [
    { sheet: 'a.png', name: 'A "dots"', about: 'Icons & a caption' },
    { sheet: 'b.png', name: 'B tiles', about: 'Tiles' },
  ],
};

await test('embeds each sheet and links it from the nav, escaping the text', () => {
  const html = renderGallery(template, manifest, (sheet) => Buffer.from(sheet));

  assert.match(html, /<title>Buttons &lt;A&amp;B&gt;<\/title>/);
  assert.match(html, /<a href="#v0">A "dots"<\/a><a href="#v1">B tiles<\/a>/);
  assert.match(html, /<section id="v1"><h2>B tiles<\/h2><p>Tiles<\/p>/);
  assert.ok(html.includes(`src="data:image/png;base64,${Buffer.from('a.png').toString('base64')}"`));
  assert.ok(html.includes('alt="A &quot;dots&quot;"'));
  assert.ok(html.includes('<p>Icons &amp; a caption</p>'));
});

await test('rejects a manifest with no variants or a sheet outside the folder', () => {
  assert.throws(() => parseManifest({ title: 'x', variants: [] }), /at least one variant/);
  assert.throws(
    () => parseManifest({ title: 'x', variants: [{ sheet: '../a.png', name: 'A', about: '' }] }),
    /variants\[0\]\.sheet must be a file name/,
  );
  assert.throws(() => parseManifest({ title: 'x', variants: [{ sheet: 'a.png', name: 'A' }] }), /variants\[0\]\.about/);
});

await test('writes index.html beside the sheets', () => {
  const dir = mkdtempSync(join(tmpdir(), 'gallery-'));
  writeFileSync(join(dir, 'a.png'), 'A');
  writeFileSync(join(dir, 'b.png'), 'B');
  writeFileSync(join(dir, 'variants.json'), JSON.stringify(manifest));

  const run = spawnSync(process.execPath, [script, dir], { encoding: 'utf8' });

  assert.equal(run.status, 0, run.stderr);
  const html = readFileSync(join(dir, 'index.html'), 'utf8');
  assert.ok(html.startsWith('<!DOCTYPE html>'));
  assert.ok(html.includes(`base64,${Buffer.from('B').toString('base64')}`));
  assert.ok(!html.includes('{{'));
});
