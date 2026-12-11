#!/usr/bin/env node
import { spawnSync } from 'node:child_process';
import { existsSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { decodeXML } from 'entities';
import { buildGallery, type Variant } from './gallery.ts';

const usage = `Render every variant of an exploration and build its review page.

Usage: node explore.ts TEST_CLASS TITLE   (from the repo root; also: npm run explore -- TEST_CLASS TITLE)

Runs TEST_CLASS (a simple class name such as ResultButtonsExploreTest) on Robolectric, then builds the page.
Prints the page path, then the path of each row (one state, English beside Estonian) whose bytes changed since the
last run that passed, one per line, then how many rows did not change.
On failure prints one line per failing test, or the compile errors, and exits 1.`;

const OUTPUT = 'app/build/outputs/explore';
const RESULTS = 'app/build/test-results/testDebugUnitTest';
const SHOWN = 'app/build/explore-shown.json';
const TAIL_LINES = 20;

if (import.meta.main) {
  const [testClass, title] = process.argv.slice(2);
  if (!testClass || !title || process.argv.length > 4 || !/^\w+$/.test(testClass)) {
    console.error(usage);
    process.exit(1);
  }
  try {
    main(testClass, title);
  } catch (error) {
    console.error((error as Error).message);
    process.exit(1);
  }
}

function main(testClass: string, title: string): void {
  rmSync(OUTPUT, { recursive: true, force: true });
  for (const file of resultFiles(testClass)) rmSync(join(RESULTS, file));

  const gradle = spawnSync(
    './gradlew',
    [':app:testDebugUnitTest', '--tests', `*.${testClass}`, '--rerun', '-q'],
    { encoding: 'utf8', maxBuffer: 1 << 30 },
  );
  if (gradle.error) throw gradle.error;
  if (gradle.status !== 0) {
    const results = resultFiles(testClass).map((file) => readFileSync(join(RESULTS, file), 'utf8'));
    console.error(failureReport(results, gradle.stdout + gradle.stderr).join('\n'));
    process.exit(1);
  }

  const { page, variants } = buildGallery(OUTPUT, title);
  const shown = existsSync(SHOWN) ? (JSON.parse(readFileSync(SHOWN, 'utf8')) as Record<string, string>) : {};
  console.log([page, ...rowReport(variants, shown, OUTPUT)].join('\n'));
  writeFileSync(SHOWN, JSON.stringify(rowHashes(variants)));
}

/**
 * The path of each row whose hash differs from its hash in `shown` or that `shown` lacks, then a line counting the rest.
 */
export function rowReport(variants: Variant[], shown: Record<string, string>, dir: string): string[] {
  const rows = variants.flatMap((v) => v.rows);
  const changed = rows.filter((row) => shown[row.file] !== row.hash).map((row) => join(dir, row.file));
  const unchanged = rows.length - changed.length;
  return [...changed, `${unchanged} ${unchanged === 1 ? 'row' : 'rows'} unchanged`];
}

/** Each row's hash by its file, as `rowReport` takes them back. */
export function rowHashes(variants: Variant[]): Record<string, string> {
  return Object.fromEntries(variants.flatMap((v) => v.rows).map((row) => [row.file, row.hash]));
}

function resultFiles(testClass: string): string[] {
  if (!existsSync(RESULTS)) return [];
  return readdirSync(RESULTS).filter((file) => file.startsWith('TEST-') && file.endsWith(`.${testClass}.xml`));
}

/**
 * Lines that say why a run failed: `<test name>: <first line of its failure message>` for each failing test case in the
 * JUnit XML `results`, else gradle's `e: ` compile errors, else the last lines of its `output`.
 */
export function failureReport(results: string[], output: string): string[] {
  const failed = results.flatMap(failedTests).map(({ name, message }) => `${name}: ${message}`);
  if (failed.length > 0) return failed;
  const lines = output.split('\n');
  const compileErrors = lines.filter((line) => line.startsWith('e: '));
  return compileErrors.length > 0 ? compileErrors : lines.join('\n').trimEnd().split('\n').slice(-TAIL_LINES);
}

/** The test cases of one JUnit XML report that have a `failure` or `error` child, with that child's first message line. */
export function failedTests(xml: string): { name: string; message: string }[] {
  return xml
    .split(/<testcase\b/)
    .slice(1)
    .flatMap((chunk) => {
      const [, attrs, body] = chunk.match(/^((?:[^>"]|"[^"]*")*)>([\s\S]*?)(?:<\/testcase>|$)/) ?? [];
      if (attrs === undefined || attrs.endsWith('/')) return [];
      const failure = body.match(/<(?:failure|error)\b((?:[^>"]|"[^"]*")*)>/)?.[1];
      if (failure === undefined) return [];
      const message = attribute(failure, 'message').split('\n')[0] || attribute(failure, 'type') || 'failed';
      return [{ name: attribute(attrs, 'name'), message }];
    });
}

function attribute(tag: string, name: string): string {
  return decodeXML(tag.match(new RegExp(`\\b${name}="([^"]*)"`))?.[1] ?? '');
}
