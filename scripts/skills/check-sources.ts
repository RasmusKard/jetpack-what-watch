#!/usr/bin/env node
import { spawnSync } from 'node:child_process';
import { decodeHTML } from 'entities';
import { mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, resolve } from 'node:path';

const usage = `Check a skill's references/sources.md against its SKILL.md and the sources themselves.

Usage: node scripts/skills/check-sources.ts <skill folder>

Reports, and exits non-zero on any of these:
- a rule id in SKILL.md (a bold "**X1.**" lead-in) with no row in sources.md, or a row for an unknown id
- a source that cannot be fetched or read
- a quote that is not in its source, compared case-insensitively with whitespace,
  markup and quote styles ignored

Source forms in the Source column:
- https://... a web page. GitHub "blob" links are read from raw.githubusercontent.com.
- https://...jar!path/in/jar a file inside a downloaded jar
- repo:<commit>:<path> a file in this git repository at that commit
- Operator decision, <YYYY-MM-DD> a rule the operator decided; the quote states the decision
  and is not fetched`;

/** Prints one line per rule and a summary for the skill at `skill`, and returns the number of problems. */
async function checkSources(skill: string): Promise<number> {
  const ruleIds = new Set(
    [...readFileSync(join(skill, 'SKILL.md'), 'utf8').matchAll(/\*\*([A-Z]+\d+)\.\*\*/g)].map((match) => match[1]),
  );
  const rows = readFileSync(join(skill, 'references/sources.md'), 'utf8')
    .split('\n')
    .map((line) => line.trim().replace(/^\|+|\|+$/g, '').split('|').map((cell) => cell.trim()))
    .filter((cells) => cells.length === 3 && /^[A-Z]+\d+$/.test(cells[0]));
  const rowIds = new Set(rows.map(([rule]) => rule));
  const cache = new Map<string, string>();

  let failures = 0;
  for (const missing of [...ruleIds].filter((id) => !rowIds.has(id)).sort()) {
    console.log(`MISSING ROW  ${missing}`);
    failures++;
  }
  for (const unknown of [...rowIds].filter((id) => !ruleIds.has(id)).sort()) {
    console.log(`UNKNOWN ID   ${unknown}`);
    failures++;
  }
  for (const [rule, source, quote] of rows) {
    if (!quote) {
      console.log(`NO QUOTE     ${rule}  ${source}`);
      failures++;
      continue;
    }
    if (/^Operator decision, \d{4}-\d{2}-\d{2}$/.test(source)) {
      console.log(`${'DECISION'.padEnd(12)} ${rule}`);
      continue;
    }
    let found: boolean;
    try {
      if (!cache.has(source)) cache.set(source, await fetchSource(source, skill));
      found = foldForQuoteMatch(cache.get(source) ?? '').includes(foldForQuoteMatch(quote));
    } catch (error) {
      console.log(`UNREADABLE   ${rule}  ${source}  (${(error as Error).message})`);
      failures++;
      continue;
    }
    console.log(`${(found ? 'OK' : 'NOT FOUND').padEnd(12)} ${rule}  ${source}`);
    if (!found) failures++;
  }
  console.log(`${ruleIds.size} rules, ${rows.length} rows, ${cache.size} sources read, ${failures} problems`);
  return failures;
}

async function fetchSource(source: string, skill: string): Promise<string> {
  if (source.startsWith('repo:')) {
    const [, commit, ...path] = source.split(':');
    const git = spawnSync('git', ['show', `${commit}:${path.join(':')}`], { cwd: skill, encoding: 'utf8' });
    if (git.status !== 0) throw new Error(`git show failed: ${git.stderr.trim() || git.error?.message}`);
    return git.stdout;
  }
  const [address, ...entry] = source.split('!');
  const url = address.replace(/^https:\/\/github\.com\/([^/]+\/[^/]+)\/blob\//, 'https://raw.githubusercontent.com/$1/');
  const response = await fetch(url, {
    headers: { 'User-Agent': 'source-check', 'Accept-Language': 'en' },
    signal: AbortSignal.timeout(60_000),
  });
  if (!response.ok) throw new Error(`HTTP Error ${response.status} ${response.statusText}`.trim());
  const body = Buffer.from(await response.arrayBuffer());
  if (!entry.length) return new TextDecoder().decode(body);
  return new TextDecoder('utf-8', { fatal: true }).decode(zipEntry(body, entry.join('!')));
}

/** Returns the bytes of the file `name` in the zip archive `zip`; throws if it is missing. */
export function zipEntry(zip: Buffer, name: string): Buffer {
  const folder = mkdtempSync(join(tmpdir(), 'check-sources-'));
  try {
    const archive = join(folder, 'archive.zip');
    writeFileSync(archive, zip);
    const unzip = spawnSync('unzip', ['-p', archive, name.replace(/[[*?]/g, '[$&]')]);
    if (unzip.status !== 0) throw new Error(`There is no item named '${name}' in the archive`);
    return unzip.stdout;
  } finally {
    rmSync(folder, { recursive: true, force: true });
  }
}

export function foldForQuoteMatch(text: string): string {
  const unmarked = text
    .replace(/<(script|style)\b[\s\S]*?<\/\1>/gi, '')
    .replace(/<\/?[A-Za-z!][^>]*>/g, '');
  return decodeHTML(unmarked)
    .replace(/\[([^\]]*)\]\([^)]*\)/g, '$1')
    .replace(/[‘’]/g, "'")
    .replace(/[“”]/g, '"')
    .replace(/[–—]/g, '-')
    .replace(/[\s*`_\\]/g, '')
    .toLowerCase();
}

if (import.meta.main) {
  const arg = process.argv[2];
  if (!arg || arg.startsWith('-')) {
    console.error(usage);
    process.exit(1);
  }
  process.exit((await checkSources(resolve(arg))) ? 1 : 0);
}
