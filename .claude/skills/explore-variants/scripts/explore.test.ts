import assert from 'node:assert/strict';
import { test } from 'node:test';
import { failedTests, failureReport } from './explore.ts';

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
  <system-out><![CDATA[<failure message="not a test failure">]]></system-out>
</testsuite>`;

await test('lists each failing test case with the first line of its message, decoded', () => {
  assert.deepEqual(failedTests(report), [
    { name: 'variant B', message: 'java.lang.AssertionError: shot is 1920x1080 > 0' },
    { name: 'variant "C"', message: 'java.lang.IllegalStateException' },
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
