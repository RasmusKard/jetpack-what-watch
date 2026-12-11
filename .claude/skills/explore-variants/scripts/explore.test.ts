import assert from 'node:assert/strict';
import { test } from 'node:test';
import { failedTests, failureReport, rowHashes, rowReport } from './explore.ts';
import { parseSidecar } from './gallery.ts';

const report = `<?xml version="1.0" encoding="UTF-8"?>
<testsuite name="com.x.ExploreTest" tests="4" skipped="0" failures="2" errors="0">
  <properties/>
  <testcase name="variant A" classname="com.x.ExploreTest" time="1.4"/>
  <testcase name="variant B" classname="com.x.ExploreTest" time="0.2">
    <failure message="java.lang.AssertionError: shot is 1920x1080 &gt; 0&#10;expected: 1&#10;but was: 2" type="java.lang.AssertionError">java.lang.AssertionError: shot
	at com.x.ExploreTest.variant B(ExploreTest.kt:12)
</failure>
  </testcase>
  <testcase name="variant &quot;C&quot;" classname="com.x.ExploreTest" time="0.2">
    <error message="" type="java.lang.IllegalStateException">trace</error>
  </testcase>
  <testcase name="variant D" classname="com.x.ExploreTest" time="0.2"/>
  <testcase name="variants" classname="com.x.ExploreTest" time="0.2">
    <failure message="java.lang.AssertionError: E: cut" type="java.lang.AssertionError">trace</failure>
    <failure message="java.lang.AssertionError: F: ring" type="java.lang.AssertionError">trace</failure>
  </testcase>
  <system-out><![CDATA[<failure message="not a test failure">]]></system-out>
</testsuite>`;

await test('lists each failure of each test case with the first line of its message, decoded', () => {
  assert.deepEqual(failedTests(report), [
    { name: 'variant B', message: 'java.lang.AssertionError: shot is 1920x1080 > 0' },
    { name: 'variant "C"', message: 'java.lang.IllegalStateException' },
    { name: 'variants', message: 'java.lang.AssertionError: E: cut' },
    { name: 'variants', message: 'java.lang.AssertionError: F: ring' },
  ]);
});

await test('lists nothing for a passing report', () => {
  const passing = '<testsuite><testcase name="a" classname="c" time="0"/><testcase name="b" classname="c" time="0"/></testsuite>';
  assert.deepEqual(failedTests(passing), []);
});

await test('reports failing tests when results exist, whatever gradle printed', () => {
  assert.deepEqual(failureReport([report], 'e: ignored'), [
    'variant B: java.lang.AssertionError: shot is 1920x1080 > 0',
    'variant "C": java.lang.IllegalStateException',
    'variants: java.lang.AssertionError: E: cut',
    'variants: java.lang.AssertionError: F: ring',
  ]);
});

await test('reports gradle e: lines when there are no results', () => {
  const output = 'Starting\ne: file:///A.kt:3:5 Unresolved reference: x\nnoise\ne: file:///B.kt:1:1 Type mismatch\n';
  assert.deepEqual(failureReport([], output), [
    'e: file:///A.kt:3:5 Unresolved reference: x',
    'e: file:///B.kt:1:1 Type mismatch',
  ]);
});

await test('reports the last 20 lines of gradle output when it has no e: lines', () => {
  const output = Array.from({ length: 30 }, (_, i) => `line ${i + 1}`).join('\n') + '\n\n';
  const lines = failureReport([], output);
  assert.equal(lines.length, 20);
  assert.equal(lines[0], 'line 11');
  assert.equal(lines.at(-1), 'line 30');
});

const sidecars = [
  {
    page: 'P',
    sheet: 'a.png',
    name: 'A',
    about: '',
    rows: [
      { file: 'a/01-start-roll.png', hash: 'a1' },
      { file: 'a/02-share-focused.png', hash: 'a2' },
    ],
  },
  { page: 'P', sheet: 'b.png', name: 'B', about: '', rows: [{ file: 'b/01-start-roll.png', hash: 'b1' }] },
].map((json, i) => parseSidecar(json, `${i}.json`));

await test('lists every row on the first run', () => {
  assert.deepEqual(rowReport(sidecars, {}, 'out'), [
    'out/a/01-start-roll.png',
    'out/a/02-share-focused.png',
    'out/b/01-start-roll.png',
    '0 rows unchanged',
  ]);
});

await test('lists only rows whose bytes changed or that are new, then counts the rest', () => {
  const shown = { 'a/01-start-roll.png': 'a1', 'a/02-share-focused.png': 'old' };

  assert.deepEqual(rowReport(sidecars, shown, 'out'), [
    'out/a/02-share-focused.png',
    'out/b/01-start-roll.png',
    '1 row unchanged',
  ]);
});

await test('lists no rows when nothing changed', () => {
  assert.deepEqual(rowReport(sidecars, rowHashes(sidecars), 'out'), ['3 rows unchanged']);
});
