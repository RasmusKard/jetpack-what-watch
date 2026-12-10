#!/usr/bin/env node
import { readFileSync, writeFileSync } from 'node:fs';
import { basename, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { escapeAttribute, escapeText } from 'entities';

const usage = `Build one HTML page from an exploration's contact sheets, for a reviewer to compare.

Usage: node gallery.ts SHEETS_DIR

SHEETS_DIR holds the sheets and a variants.json:
  { "title": "Result screen buttons",
    "variants": [{ "sheet": "result-buttons-a.png", "name": "A. Icon dots", "about": "What it tries." }] }
Writes SHEETS_DIR/index.html with every sheet embedded, so the one file can be sent on its own.`;

if (import.meta.main) {
  const dir = process.argv[2];
  if (!dir || process.argv.length > 3) {
    console.error(usage);
    process.exit(1);
  }
  try {
    const template = readFileSync(fileURLToPath(new URL('../gallery.html', import.meta.url)), 'utf8');
    const manifest = parseManifest(JSON.parse(readFileSync(join(dir, 'variants.json'), 'utf8')));
    const html = renderGallery(template, manifest, (sheet) => readFileSync(join(dir, sheet)));
    const out = join(dir, 'index.html');
    writeFileSync(out, html);
    console.log(out);
  } catch (error) {
    console.error((error as Error).message);
    process.exit(1);
  }
}

export interface Variant {
  sheet: string;
  name: string;
  about: string;
}

export interface Manifest {
  title: string;
  variants: Variant[];
}

/**
 * Fills `template`'s {{title}}, {{nav}} and {{variants}}, embedding each sheet that `readSheet` returns as a PNG data URL.
 * Throws when a sheet is not a PNG or the sheets differ in width, since the page shows them all at one scale.
 */
export function renderGallery(template: string, manifest: Manifest, readSheet: (sheet: string) => Buffer): string {
  const sheets = manifest.variants.map((v) => readSheet(v.sheet));
  const widths = manifest.variants.map((v, i) => pngWidth(v.sheet, sheets[i]));
  if (new Set(widths).size > 1) {
    const each = manifest.variants.map((v, i) => `${v.sheet} is ${widths[i]} px`).join(', ');
    throw new Error(`sheets differ in width (${each}): render each with ContactSheet's default columns`);
  }
  const nav = manifest.variants.map((v, i) => `<a href="#v${i}">${escapeText(v.name)}</a>`).join('');
  const variants = manifest.variants
    .map((v, i) => {
      const src = `data:image/png;base64,${sheets[i].toString('base64')}`;
      return `<section id="v${i}"><h2>${escapeText(v.name)}</h2><p>${escapeText(v.about)}</p>` +
        `<div class="frame"><img src="${src}" alt="${escapeAttribute(v.name)}"></div></section>`;
    })
    .join('\n');
  const fills: Record<string, string> = { title: escapeText(manifest.title), nav, variants };
  return template.replace(/\{\{(title|nav|variants)\}\}/g, (_, key: string) => fills[key]);
}

function pngWidth(sheet: string, png: Buffer): number {
  const signature = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);
  if (png.length < 24 || !png.subarray(0, 8).equals(signature)) throw new Error(`${sheet} is not a PNG`);
  return png.readUInt32BE(16);
}

/** Checks variants.json's shape; throws naming the first field that is wrong. */
export function parseManifest(json: unknown): Manifest {
  const m = json as Partial<Manifest>;
  if (typeof m?.title !== 'string') throw new Error('variants.json: "title" must be a string');
  if (!Array.isArray(m.variants) || m.variants.length === 0) {
    throw new Error('variants.json: "variants" must list at least one variant');
  }
  m.variants.forEach((v: Partial<Variant>, i) => {
    for (const key of ['sheet', 'name', 'about'] as const) {
      if (typeof v?.[key] !== 'string') throw new Error(`variants.json: variants[${i}].${key} must be a string`);
    }
    if (basename(v.sheet!) !== v.sheet) {
      throw new Error(`variants.json: variants[${i}].sheet must be a file name in the sheets folder`);
    }
  });
  return m as Manifest;
}
