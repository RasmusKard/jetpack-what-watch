#!/usr/bin/env node
import { readdirSync, readFileSync, writeFileSync } from 'node:fs';
import { basename, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { escapeAttribute, escapeText } from 'entities';

const usage = `Build one HTML page from an exploration's contact sheets, for a reviewer to compare.

Usage: node gallery.ts SHEETS_DIR

SHEETS_DIR holds one JSON sidecar per variant, written beside its sheet by the test, each naming the page's title:
  { "page": "Result buttons", "sheet": "a-icon-dots.png", "name": "A. Icon dots", "about": "What it tries.",
    "rows": [{ "file": "a-icon-dots/01-start-roll.png", "hash": "<sha-256 of that file>" }] }
Writes SHEETS_DIR/index.html with every sheet embedded, so the one file can be sent on its own.
Prints the page's path.`;

if (import.meta.main) {
  const [dir] = process.argv.slice(2);
  if (!dir || process.argv.length > 3) {
    console.error(usage);
    process.exit(1);
  }
  try {
    console.log(buildGallery(dir).page);
  } catch (error) {
    console.error((error as Error).message);
    process.exit(1);
  }
}

/**
 * Writes `index.html` into `dir` from its sidecars, titled by their page, and returns its path and the variants it shows.
 * Throws when the sidecars name different pages.
 */
export function buildGallery(dir: string): { page: string; variants: Variant[] } {
  const template = readFileSync(fileURLToPath(new URL('../gallery.html', import.meta.url)), 'utf8');
  const variants = readdirSync(dir)
    .filter((file) => file.endsWith('.json'))
    .sort()
    .map((file) => parseSidecar(JSON.parse(readFileSync(join(dir, file), 'utf8')), file));
  if (variants.length === 0) throw new Error(`${dir} has no variant sidecars (*.json)`);
  const titles = [...new Set(variants.map((v) => v.page))];
  if (titles.length > 1) throw new Error(`the sidecars name different pages (${titles.join(', ')}): render one page per run`);
  const page = join(dir, 'index.html');
  writeFileSync(page, renderGallery(template, { title: titles[0], variants }, (sheet) => readFileSync(join(dir, sheet))));
  return { page, variants };
}

export interface Variant {
  /** The title of the page the variant was rendered on. */
  page: string;
  sheet: string;
  name: string;
  about: string;
  /** One file per state, the English and Estonian shot side by side, relative to the sheets folder. */
  rows: Row[];
}

export interface Row {
  file: string;
  hash: string;
}

export interface Gallery {
  title: string;
  variants: Variant[];
}

/**
 * Fills `template`'s {{title}}, {{nav}} and {{variants}}, embedding each sheet that `readSheet` returns as a PNG data URL.
 * Throws when a sheet is not a PNG or the sheets differ in width, since the page shows them all at one scale.
 */
export function renderGallery(template: string, gallery: Gallery, readSheet: (sheet: string) => Buffer): string {
  const sheets = gallery.variants.map((v) => readSheet(v.sheet));
  const widths = gallery.variants.map((v, i) => pngWidth(v.sheet, sheets[i]));
  if (new Set(widths).size > 1) {
    const each = gallery.variants.map((v, i) => `${v.sheet} is ${widths[i]} px`).join(', ');
    throw new Error(`sheets differ in width (${each}): render each with ContactSheet's default columns`);
  }
  const nav = gallery.variants.map((v, i) => `<a href="#v${i}">${escapeText(v.name)}</a>`).join('');
  const variants = gallery.variants
    .map((v, i) => {
      const src = `data:image/png;base64,${sheets[i].toString('base64')}`;
      return `<section id="v${i}"><h2>${escapeText(v.name)}</h2><p>${escapeText(v.about)}</p>` +
        `<div class="frame"><img src="${src}" alt="${escapeAttribute(v.name)}"></div></section>`;
    })
    .join('\n');
  const fills: Record<string, string> = { title: escapeText(gallery.title), nav, variants };
  return template.replace(/\{\{(title|nav|variants)\}\}/g, (_, key: string) => fills[key]);
}

function pngWidth(sheet: string, png: Buffer): number {
  const signature = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);
  if (png.length < 24 || !png.subarray(0, 8).equals(signature)) throw new Error(`${sheet} is not a PNG`);
  return png.readUInt32BE(16);
}

/** Checks one variant sidecar's shape; throws naming the sidecar `file` and the first field that is wrong. */
export function parseSidecar(json: unknown, file: string): Variant {
  const v = json as Partial<Variant>;
  for (const key of ['page', 'sheet', 'name', 'about'] as const) {
    if (typeof v?.[key] !== 'string') throw new Error(`${file}: "${key}" must be a string`);
  }
  if (basename(v.sheet!) !== v.sheet) throw new Error(`${file}: "sheet" must be a file name in the sheets folder`);
  const rowsValid =
    Array.isArray(v.rows) && v.rows.every((row: Partial<Row>) => typeof row?.file === 'string' && typeof row.hash === 'string');
  if (!rowsValid) throw new Error(`${file}: "rows" must be a list of { "file", "hash" } strings`);
  return v as Variant;
}
