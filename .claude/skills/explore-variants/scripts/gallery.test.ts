import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdtempSync, readFileSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { test } from 'node:test';
import { buildGallery, parseSidecar, renderGallery } from './gallery.ts';

const script = fileURLToPath(new URL('gallery.ts', import.meta.url));
const template = '<title>{{title}}</title><nav>{{nav}}</nav>{{variants}}';
const gallery = {
  title: 'Buttons <A&B>',
  variants: [
    { page: 'Buttons <A&B>', sheet: 'a.png', name: 'A "dots"', about: 'Icons & a caption', rows: [{ file: 'a/01-start.png', hash: '1' }] },
    { page: 'Buttons <A&B>', sheet: 'b.png', name: 'B tiles', about: 'Tiles', rows: [] },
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
  const html = renderGallery(template, gallery, (sheet) => png(2016, sheet));

  assert.match(html, /<title>Buttons &lt;A&amp;B&gt;<\/title>/);
  assert.match(html, /<a href="#v0">A "dots"<\/a><a href="#v1">B tiles<\/a>/);
  assert.match(html, /<section id="v1"><h2>B tiles<\/h2><p>Tiles<\/p>/);
  assert.ok(html.includes(`src="data:image/png;base64,${png(2016, 'a.png').toString('base64')}"`));
  assert.ok(html.includes('alt="A &quot;dots&quot;"'));
  assert.ok(html.includes('<p>Icons &amp; a caption</p>'));
});

await test('fits the widest sheet to the page and the rest at its scale', () => {
  const html = renderGallery(template, gallery, (sheet) => png(sheet === 'a.png' ? 2016 : 672, sheet));

  assert.deepEqual([...html.matchAll(/style="--fit: ([^"]*)"/g)].map((m) => m[1]), ['100%', '33.3333%']);
});

await test('refuses a file that is not a PNG', () => {
  assert.throws(() => renderGallery(template, gallery, () => Buffer.from('not a png')), /a\.png is not a PNG/);
});

await test('rejects a sidecar with a missing field, a sheet outside the folder or a row without its hash', () => {
  const sidecar = { page: 'P', sheet: 'a.png', name: 'A', about: '', rows: [{ file: 'a/01-start.png', hash: 'ab' }] };
  assert.deepEqual(parseSidecar(sidecar, 'a.json'), sidecar);
  assert.throws(() => parseSidecar({ ...sidecar, sheet: '../a.png' }, 'a.json'), /a\.json: "sheet" must be a file name/);
  assert.throws(() => parseSidecar({ ...sidecar, about: undefined }, 'a.json'), /a\.json: "about" must be a string/);
  assert.throws(() => parseSidecar({ ...sidecar, page: undefined }, 'a.json'), /a\.json: "page" must be a string/);
  assert.throws(() => parseSidecar({ ...sidecar, rows: undefined }, 'a.json'), /a\.json: "rows" must be a list/);
  assert.throws(() => parseSidecar({ ...sidecar, rows: [{ file: 'a/01.png' }] }, 'a.json'), /"rows" must be a list/);
});

function sheetsDir(variants = gallery.variants): string {
  const dir = mkdtempSync(join(tmpdir(), 'gallery-'));
  for (const [i, v] of variants.entries()) {
    writeFileSync(join(dir, v.sheet), png(2016, 'AB'[i]));
    writeFileSync(join(dir, `${v.sheet.replace('.png', '')}.json`), JSON.stringify(v));
  }
  return dir;
}

await test('writes index.html beside the sheets, titled by their page, and returns the variants', () => {
  const dir = sheetsDir();

  const { page, variants } = buildGallery(dir);

  assert.equal(page, join(dir, 'index.html'));
  assert.deepEqual(variants, gallery.variants);
  const html = readFileSync(page, 'utf8');
  assert.ok(html.startsWith('<!DOCTYPE html>'));
  assert.ok(html.includes('<title>Buttons &lt;A&amp;B&gt;</title>'));
  assert.ok(html.includes(`base64,${png(2016, 'B').toString('base64')}`));
  assert.ok(!html.includes('{{'));
});

await test('refuses a folder with no sidecars', () => {
  assert.throws(() => buildGallery(mkdtempSync(join(tmpdir(), 'gallery-'))), /no variant sidecars/);
});

await test('refuses sidecars from different pages', () => {
  const [a, b] = gallery.variants;
  const dir = sheetsDir([a, { ...b, page: 'Other' }]);

  assert.throws(() => buildGallery(dir), /the sidecars name different pages \(Buttons <A&B>, Other\)/);
});

await test('the CLI prints the page path, and its usage when the folder is missing', () => {
  const dir = sheetsDir();

  const ok = spawnSync(process.execPath, [script, dir], { encoding: 'utf8' });
  const bad = spawnSync(process.execPath, [script], { encoding: 'utf8' });

  assert.equal(ok.status, 0, ok.stderr);
  assert.equal(ok.stdout.trim(), join(dir, 'index.html'));
  assert.equal(bad.status, 1);
  assert.match(bad.stderr, /Usage: node gallery\.ts SHEETS_DIR\n/);
});
