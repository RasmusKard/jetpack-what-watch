#!/usr/bin/env node
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { copyFileSync, mkdirSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { basename, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const usage = `Export the theme and icons in the form the Claude Design System artifact takes.

Usage: node scripts/design/export.ts <out folder>

Writes, from the code at HEAD:
- <out>/project/tokens.json   colours, type, spacing, radii, focus and opacity, each token's
                              usage taken from docs/theme.md
- <out>/project/fonts/        the font file tokens.json names
- <out>/assets/Icons/*.svg    every line icon in res/drawable, drawn in Linen
- <out>/assets/Logo/*.svg     the die mark

Fails, naming the token, if docs/theme.md gives a token no job.`;

const repo = fileURLToPath(new URL('../..', import.meta.url));
const ui = join(repo, 'app/src/main/java/com/rasmuskard/whatwatch/ui');
const drawables = join(repo, 'app/src/main/res/drawable');
const font = 'atkinson_hyperlegible_next.ttf';
const logo = new Set(['ic_die_mark']);
const notIcons = new Set(['ic_launcher_foreground', 'app_banner_foreground', 'tmdb_logo']);

type Token = { name: string; value: string; usage: string };
type Style = { name: string; fontSize: string; lineHeight: string; fontWeight: number; letterSpacing?: string; usage: string };

if (import.meta.main) {
  const out = process.argv[2];
  if (!out || out.startsWith('-')) {
    console.error(usage);
    process.exit(1);
  }
  main(out);
}

function main(out: string): void {
  const read = (path: string) => readFileSync(join(ui, path), 'utf8');
  const jobs = themeJobs(readFileSync(join(repo, 'docs/theme.md'), 'utf8'));
  const tokens = tokensJson(
    {
      color: read('theme/Color.kt'),
      type: read('theme/Type.kt'),
      spacing: read('theme/Spacing.kt'),
      shape: read('theme/Shape.kt'),
      focus: read('component/FocusLook.kt'),
      button: read('component/AppButton.kt'),
      dialog: read('component/AppDialog.kt'),
    },
    jobs,
    execFileSync('git', ['rev-parse', '--short', 'HEAD'], { cwd: repo, encoding: 'utf8' }).trim(),
  );
  mkdirSync(join(out, 'project/fonts'), { recursive: true });
  writeFileSync(join(out, 'project/tokens.json'), JSON.stringify(tokens, null, 2) + '\n');
  copyFileSync(join(repo, 'app/src/main/res/font', font), join(out, 'project/fonts', font));

  for (const group of ['Icons', 'Logo']) mkdirSync(join(out, 'assets', group), { recursive: true });
  let icons = 0;
  for (const file of readdirSync(drawables).filter((f) => f.endsWith('.xml')).sort()) {
    const name = basename(file, '.xml');
    if (notIcons.has(name)) continue;
    const group = logo.has(name) ? 'Logo' : 'Icons';
    writeFileSync(join(out, 'assets', group, `${name}.svg`), vectorToSvg(readFileSync(join(drawables, file), 'utf8')));
    if (group === 'Icons') icons++;
  }
  console.log(`Wrote tokens.json (${tokens.color.tokens.length} colours), the font and ${icons} icons to ${out}`);
}

/** Every token, read from the theme sources, with its job from docs/theme.md. */
export function tokensJson(src: Record<'color' | 'type' | 'spacing' | 'shape' | 'focus' | 'button' | 'dialog', string>, jobs: Map<string, string>, ref: string) {
  const job = (name: string, ...aliases: string[]) => {
    const found = [name, ...aliases].map((n) => jobs.get(n.toLowerCase())).find(Boolean);
    assert(found, `docs/theme.md gives ${name} no job`);
    return found;
  };

  const palette = [...block(src.color, 'object Palette').matchAll(/val (\w+) = Color\(color = 0xFF([0-9A-F]{6})\)/g)].map(
    ([, name, hex]) => ({ name: lower(name), value: `#${hex}`, usage: `${name}. ${job(name)}` }),
  );
  const filters = [...block(src.color, 'object FilterColors').matchAll(/val (\w+) = Palette\.(\w+)/g)].map(([, name, colour]) => ({
    name: `filter${name}`,
    value: `{${lower(colour)}}`,
    usage: `The ${name} filter's colour. ${job('FilterColors')}`,
  }));
  const roles = [...block(src.color, 'darkColorScheme(').matchAll(/(\w+) = (\w+),/g)].map(([, name, colour]) => ({
    name,
    value: `{${lower(colour)}}`,
    usage: job(name),
  }));

  const weights: Record<string, number> = { Normal: 400, SemiBold: 600, Bold: 700, ExtraBold: 800 };
  const styles = [...src.type.matchAll(/(\w+) =\s*style\(AtkinsonHyperlegibleNext, FontWeight\.(\w+), (\d+)\.sp, (\d+)\.sp\)(\s*\.copy\(letterSpacing = \(([-\d.]+)\)\.em\))?/g)].map(
    ([, name, weight, size, lineHeight, , spacing]): Style => ({
      name,
      fontSize: `${size}px`,
      lineHeight: `${lineHeight}px`,
      fontWeight: weights[weight],
      ...(spacing ? { letterSpacing: `${spacing}em` } : {}),
      usage: job(name),
    }),
  );
  const groups = ['Display', 'Headline', 'Title', 'Body', 'Label'].map((group) => ({
    name: group,
    family: 'sans',
    styles: styles.filter((s) => s.name.startsWith(group.toLowerCase())),
  }));
  groups.push({ name: 'App', family: 'sans', styles: styles.filter((s) => !groups.some((g) => g.styles.includes(s))) });

  const spacing = [...src.spacing.matchAll(/val (\w+) = (\d+)\.dp/g)].map(([, name, dp]) => ({ name, value: `${dp}px`, usage: job(name) }));
  const radius = [...src.shape.matchAll(/(\w+) = RoundedCornerShape\((\d+)\.dp\)/g)].map(([, name, dp]) =>
    name === 'ButtonShape' ? { name: 'button', value: `${dp}px`, usage: job(name) } : { name, value: `${dp}px`, usage: job(name) },
  );

  const constant = (text: string, name: string) => {
    const match = new RegExp(`${name} = ([\\d.]+)(?:f|\\.dp)`).exec(text);
    assert(match, `${name} not found`);
    return match[1];
  };
  const focus: Token[] = [
    { name: 'focusRingWidth', value: `${constant(src.focus, 'FocusRingWidth')}px`, usage: `The Ice focus ring's stroke. ${job('Focus')}` },
    { name: 'focusRingGap', value: `${constant(src.focus, 'FocusRingGap')}px`, usage: 'Space between a focused element and its ring.' },
    { name: 'focusScale', value: constant(src.focus, 'FOCUSED_SCALE'), usage: 'A focused element grows to this scale; pressed, it returns to 1 and keeps the ring.' },
    { name: 'outlineWidth', value: `${constant(src.focus, 'OutlineWidth')}px`, usage: 'Every outline, drawn inside the edge like a CSS border.' },
  ];
  const opacity: Token[] = [
    { name: 'scrimOpacity', value: constant(src.dialog, 'SCRIM_ALPHA'), usage: 'The black scrim behind a dialog.' },
    { name: 'disabledContainerOpacity', value: constant(src.button, 'DISABLED_CONTAINER_ALPHA'), usage: "A disabled button's Plum fill." },
    { name: 'disabledContentOpacity', value: constant(src.button, 'DISABLED_CONTENT_ALPHA'), usage: "A disabled button's Linen text." },
  ];

  return {
    name: 'what.watch',
    version: 2,
    color: { themes: [{ id: 'dark', name: 'Reels' }], tokens: [...palette, ...filters, ...roles] },
    type: {
      fonts: [{ family: 'Atkinson Hyperlegible Next', file: `fonts/${font}`, weight: '200 800' }],
      families: { sans: '"Atkinson Hyperlegible Next", sans-serif' },
      groups,
    },
    spacing: { tokens: spacing },
    radius: { tokens: radius },
    focus: { tokens: focus },
    opacity: { tokens: opacity },
    meta: { source: 'github', repo: 'RasmusKard/jetpack-what-watch', ref, docs: 'docs/theme.md' },
  };
}

/**
 * Each name in the first column of docs/theme.md's tables, lowercased, mapped to its job: the
 * table's last column. Also `FilterColors` and `Focus`, the paragraphs that introduce them.
 */
export function themeJobs(markdown: string): Map<string, string> {
  const jobs = new Map<string, string>();
  for (const line of markdown.split('\n')) {
    const cells = line.trim().replace(/^\||\|$/g, '').split('|').map((c) => c.trim());
    if (!line.trim().startsWith('|') || cells.length < 2 || /^-+$/.test(cells[0])) continue;
    for (const name of cells[0].split(',')) jobs.set(name.replace(/`/g, '').trim().toLowerCase(), cells.at(-1)!);
  }
  const paragraph = (start: string) => markdown.split('\n').find((l) => l.startsWith(start));
  jobs.set('filtercolors', paragraph('`FilterColors` gives')!.replace(/^`FilterColors` gives each filter its colour, for /, 'Colours '));
  jobs.set('focus', paragraph('One focus look everywhere')!);
  return jobs;
}

/** An Android vector drawable as an SVG, with black ink drawn in Linen. */
export function vectorToSvg(xml: string): string {
  const attr = (tag: string, name: string) => new RegExp(`android:${name}="([^"]*)"`).exec(tag)?.[1];
  const root = /<vector[^>]*>/s.exec(xml)![0];
  const lines = [
    `<svg xmlns="http://www.w3.org/2000/svg" width="${attr(root, 'width')!.replace('dp', '')}" height="${attr(root, 'height')!.replace('dp', '')}" viewBox="0 0 ${attr(root, 'viewportWidth')} ${attr(root, 'viewportHeight')}">`,
  ];
  for (const [tag] of xml.matchAll(/<group[^>]*>|<\/group>|<path[^>]*\/>/gs)) {
    if (tag === '</group>') lines.push('</g>');
    else if (tag.startsWith('<group')) {
      const [x, y] = [attr(tag, 'translateX') ?? '0', attr(tag, 'translateY') ?? '0'];
      assert(!/rotation|scaleX|scaleY/.test(tag), 'groups that rotate or scale are not converted');
      lines.push(x === '0' && y === '0' ? '<g>' : `<g transform="translate(${x} ${y})">`);
    } else lines.push(svgPath(tag, attr));
  }
  return [...lines, '</svg>', ''].join('\n');
}

function svgPath(tag: string, attr: (tag: string, name: string) => string | undefined): string {
  const stroke = colour(attr(tag, 'strokeColor'));
  const strokeAttrs = [['strokeWidth', 'stroke-width'], ['strokeLineCap', 'stroke-linecap'], ['strokeLineJoin', 'stroke-linejoin']]
    .filter(() => stroke)
    .flatMap(([android, svg]) => (attr(tag, android) ? [`${svg}="${attr(tag, android)}"`] : []));
  const parts = [
    `d="${attr(tag, 'pathData')}"`,
    `fill="${colour(attr(tag, 'fillColor')) ?? 'none'}"`,
    ...(stroke ? [`stroke="${stroke}"`] : []),
    ...strokeAttrs,
    ...(attr(tag, 'fillType') === 'evenOdd' ? ['fill-rule="evenodd"'] : []),
  ];
  return `<path ${parts.join(' ')}/>`;
}

function colour(value: string | undefined): string | undefined {
  if (!value) return undefined;
  const hex = value.replace('#', '').slice(-6).toUpperCase();
  return hex === '000000' ? '#F6EEE8' : `#${hex}`;
}

function block(text: string, start: string): string {
  const from = text.indexOf(start);
  assert(from >= 0, `${start} not found`);
  const end = text.indexOf('\n}', from);
  return text.slice(from, end < 0 ? undefined : end + 2);
}

function lower(name: string): string {
  return name[0].toLowerCase() + name.slice(1);
}
