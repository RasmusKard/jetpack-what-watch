import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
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
    { sheet: 'a.png', strip: 'a.part.png', name: 'A "dots"', about: 'Icons & a caption' },
    { sheet: 'b.png', strip: 'b.part.png', name: 'B tiles', about: 'Tiles' },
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

await test('refuses sheets of different widths, or a file that is not a PNG', () => {
  assert.throws(
    () => renderGallery(template, gallery, (sheet) => png(sheet === 'a.png' ? 2016 : 1008, sheet)),
    /sheets differ in width \(a\.png is 2016 px, b\.png is 1008 px\)/,
  );
  assert.throws(() => renderGallery(template, gallery, () => Buffer.from('not a png')), /a\.png is not a PNG/);
});

await test('rejects a sidecar with a missing field or a file outside the folder', () => {
  const sidecar = { sheet: 'a.png', strip: 'a.part.png', name: 'A', about: '' };
  assert.deepEqual(parseSidecar(sidecar, 'a.json'), sidecar);
  assert.throws(() => parseSidecar({ ...sidecar, sheet: '../a.png' }, 'a.json'), /a\.json: "sheet" must be a file name/);
  assert.throws(() => parseSidecar({ ...sidecar, strip: 'x/a.png' }, 'a.json'), /"strip" must be a file name/);
  assert.throws(() => parseSidecar({ ...sidecar, about: undefined }, 'a.json'), /a\.json: "about" must be a string/);
});

function sheetsDir(): string {
  const dir = mkdtempSync(join(tmpdir(), 'gallery-'));
  for (const [i, v] of gallery.variants.entries()) {
    writeFileSync(join(dir, v.sheet), png(2016, 'AB'[i]));
    writeFileSync(join(dir, v.strip), png(500, 'strip'));
    writeFileSync(join(dir, `${v.sheet.replace('.png', '')}.json`), JSON.stringify(v));
  }
  return dir;
}

await test('writes index.html beside the sheets and returns the strips', () => {
  const dir = sheetsDir();

  const { page, strips } = buildGallery(dir, 'Buttons');

  assert.equal(page, join(dir, 'index.html'));
  assert.deepEqual(strips, [join(dir, 'a.part.png'), join(dir, 'b.part.png')]);
  const html = readFileSync(page, 'utf8');
  assert.ok(html.startsWith('<!DOCTYPE html>'));
  assert.ok(html.includes(`base64,${png(2016, 'B').toString('base64')}`));
  assert.ok(!html.includes(png(500, 'strip').toString('base64')));
  assert.ok(!html.includes('{{'));
});

await test('refuses a folder with no sidecars or a sidecar whose strip is missing', () => {
  assert.throws(() => buildGallery(mkdtempSync(join(tmpdir(), 'gallery-')), 'x'), /no variant sidecars/);
  const dir = sheetsDir();
  rmSync(join(dir, 'b.part.png'));
  assert.throws(() => buildGallery(dir, 'x'), /B tiles: strip b\.part\.png is missing/);
});

await test('the CLI prints the page path, and its usage when the title is missing', () => {
  const dir = sheetsDir();

  const ok = spawnSync(process.execPath, [script, dir, 'Buttons'], { encoding: 'utf8' });
  const bad = spawnSync(process.execPath, [script, dir], { encoding: 'utf8' });

  assert.equal(ok.status, 0, ok.stderr);
  assert.equal(ok.stdout.trim(), join(dir, 'index.html'));
  assert.equal(bad.status, 1);
  assert.match(bad.stderr, /Usage: node gallery\.ts SHEETS_DIR TITLE/);
});
