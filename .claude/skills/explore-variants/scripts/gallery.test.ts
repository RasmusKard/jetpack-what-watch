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

/** A PNG signature and IHDR header for an image `width` px wide, tagged so tests can tell sheets apart. */
function png(width: number, tag: string): Buffer {
  const header = Buffer.alloc(24);
  Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]).copy(header);
  header.writeUInt32BE(width, 16);
  return Buffer.concat([header, Buffer.from(tag)]);
}

await test('embeds each sheet and links it from the nav, escaping the text', () => {
  const html = renderGallery(template, manifest, (sheet) => png(2016, sheet));

  assert.match(html, /<title>Buttons &lt;A&amp;B&gt;<\/title>/);
  assert.match(html, /<a href="#v0">A "dots"<\/a><a href="#v1">B tiles<\/a>/);
  assert.match(html, /<section id="v1"><h2>B tiles<\/h2><p>Tiles<\/p>/);
  assert.ok(html.includes(`src="data:image/png;base64,${png(2016, 'a.png').toString('base64')}"`));
  assert.ok(html.includes('alt="A &quot;dots&quot;"'));
  assert.ok(html.includes('<p>Icons &amp; a caption</p>'));
});

await test('refuses sheets of different widths, or a file that is not a PNG', () => {
  assert.throws(
    () => renderGallery(template, manifest, (sheet) => png(sheet === 'a.png' ? 2016 : 1008, sheet)),
    /sheets differ in width \(a\.png is 2016 px, b\.png is 1008 px\)/,
  );
  assert.throws(() => renderGallery(template, manifest, () => Buffer.from('not a png')), /a\.png is not a PNG/);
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
  writeFileSync(join(dir, 'a.png'), png(2016, 'A'));
  writeFileSync(join(dir, 'b.png'), png(2016, 'B'));
  writeFileSync(join(dir, 'variants.json'), JSON.stringify(manifest));

  const run = spawnSync(process.execPath, [script, dir], { encoding: 'utf8' });

  assert.equal(run.status, 0, run.stderr);
  const html = readFileSync(join(dir, 'index.html'), 'utf8');
  assert.ok(html.startsWith('<!DOCTYPE html>'));
  assert.ok(html.includes(`base64,${png(2016, 'B').toString('base64')}`));
  assert.ok(!html.includes('{{'));
});
