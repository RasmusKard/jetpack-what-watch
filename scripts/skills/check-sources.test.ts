import assert from 'node:assert/strict';
import { test } from 'node:test';
import { foldForQuoteMatch, zipEntry } from './check-sources.ts';

const jar = Buffer.from(
  'UEsDBAoAAAAAAAmXg13inFOlBwAAAAcAAAAHABwAYS9zLnR4dFVUCQADMZ8RazGfEWt1eAsAAQT2AQAABAAAAABzdG9yZWQKUEsDBBQAAgAIAAmXg11Y20vHJQAAAIAAAAAIABwAYS9iL0Qua3RVVAkAAzGfEWsxnxFrdXgLAAEE9gEAAAQAAAAAc8tPLi1WyM0vSy1WKMlXKMlIVUjLLCouUUjOyMxJ0VNwo7E8AFBLAQIeAwoAAAAAAAmXg13inFOlBwAAAAcAAAAHABgAAAAAAAAAAACkgQAAAABhL3MudHh0VVQFAAMxnxFrdXgLAAEE9gEAAAQAAAAAUEsBAh4DFAACAAgACZeDXVjbS8clAAAAgAAAAAgAGAAAAAAAAQAAAKSBSAAAAGEvYi9ELmt0VVQFAAMxnxFrdXgLAAEE9gEAAAQAAAAAUEsFBgAAAAACAAIAmwAAAK8AAAAAAA==',
  'base64',
);

await test('reads a stored and a deflated file from a jar', () => {
  assert.equal(zipEntry(jar, 'a/s.txt').toString(), 'stored\n');
  assert.equal(zipEntry(jar, 'a/b/D.kt').toString(), 'Focus moves to the first child. '.repeat(4));
});

await test('a missing jar entry is an error', () => {
  assert.throws(() => zipEntry(jar, 'a/missing.kt'), /no item named 'a\/missing\.kt'/);
});

await test('a jar entry name is read literally, not as a pattern', () => {
  const jar = Buffer.from('UEsDBAoAAAAAAE6ag13xhmx6AwAAAAMAAAAJAAAAYS93WzFdLmt0b25lUEsDBAoAAAAAAE6ag1074eH3AgAAAAIAAAAHAAAAYS94MS5rdHgxUEsBAh4DCgAAAAAATpqDXfGGbHoDAAAAAwAAAAkAAAAAAAAAAQAAAKSBAAAAAGEvd1sxXS5rdFBLAQIeAwoAAAAAAE6ag1074eH3AgAAAAIAAAAHAAAAAAAAAAEAAACkgSoAAABhL3gxLmt0UEsFBgAAAAACAAIAbAAAAFEAAAAAAA==', 'base64');
  assert.equal(zipEntry(jar, 'a/w[1].kt').toString(), 'one');
  assert.throws(() => zipEntry(jar, 'a/x?.kt'), /no item named/);
});

await test('a quote matches across every HTML entity a page may use', () => {
  const page = '<p>caf&eacute; &rarr; 3&times;4 a&ampb &#147;quoted&#148;</p>';
  assert.ok(foldForQuoteMatch(page).includes(foldForQuoteMatch('café → 3×4 a&b "quoted"')));
});

await test('a quote matches its source through markup, entities, links and quote styles', () => {
  const page =
    '<p>Use <code>Modifier.focusRestorer()</code> so focus&nbsp;returns to the <a href="#x">last</a> item &mdash; it&#8217;s the <script>x()</script>default.</p>';
  const quote = "Use `Modifier.focusRestorer()` so focus returns to the [last](https://x) item - it's the default.";
  assert.ok(foldForQuoteMatch(page).includes(foldForQuoteMatch(quote)));
  assert.ok(!foldForQuoteMatch(page).includes(foldForQuoteMatch('focus returns to the first item')));
});
