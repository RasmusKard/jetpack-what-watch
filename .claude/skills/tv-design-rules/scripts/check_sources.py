#!/usr/bin/env python3
"""Check a skill's references/sources.md against its SKILL.md and the sources themselves.

Usage: python3 -I scripts/check_sources.py [skill folder]   (default: this script's skill)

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
  and is not fetched
"""
import html
import io
import pathlib
import re
import subprocess
import sys
import urllib.request
import zipfile

skill = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else pathlib.Path(__file__).parent.parent).resolve()
rule_ids = set(re.findall(r"\*\*([A-Z]+\d+)\.\*\*", (skill / "SKILL.md").read_text()))
rows = []
for line in (skill / "references/sources.md").read_text().splitlines():
    cells = [c.strip() for c in line.strip().strip("|").split("|")]
    if len(cells) == 3 and re.fullmatch(r"[A-Z]+\d+", cells[0]):
        rows.append(cells)

cache = {}


def fetch(source):
    if source in cache:
        return cache[source]
    if source.startswith("repo:"):
        _, commit, path = source.split(":", 2)
        text = subprocess.run(["git", "show", f"{commit}:{path}"], cwd=skill, capture_output=True, text=True, check=True).stdout
    else:
        url, _, entry = source.partition("!")
        url = re.sub(r"^https://github\.com/([^/]+/[^/]+)/blob/", r"https://raw.githubusercontent.com/\1/", url)
        request = urllib.request.Request(url, headers={"User-Agent": "source-check"})
        with urllib.request.urlopen(request, timeout=60) as response:
            body = response.read()
        text = zipfile.ZipFile(io.BytesIO(body)).read(entry).decode() if entry else body.decode("utf-8", "replace")
    cache[source] = text
    return text


def normalize(text):
    text = re.sub(r"<(script|style)\b.*?</\1>", "", text, flags=re.S | re.I)
    text = html.unescape(re.sub(r"</?[A-Za-z!][^>]*>", "", text))
    text = re.sub(r"\[([^\]]*)\]\([^)]*\)", r"\1", text)
    text = text.translate(str.maketrans("‘’“”–— ", "''\"\"-- "))
    return re.sub(r"[\s*`_\\]", "", text).lower()


failures = 0
for missing in sorted(rule_ids - {r[0] for r in rows}):
    print(f"MISSING ROW  {missing}")
    failures += 1
for unknown in sorted({r[0] for r in rows} - rule_ids):
    print(f"UNKNOWN ID   {unknown}")
    failures += 1
for rule, source, quote in rows:
    if not quote:
        print(f"NO QUOTE     {rule}  {source}")
        failures += 1
        continue
    if re.fullmatch(r"Operator decision, \d{4}-\d{2}-\d{2}", source):
        print(f"{'DECISION':<12} {rule}")
        continue
    try:
        found = normalize(quote) in normalize(fetch(source))
    except Exception as error:
        print(f"UNREADABLE   {rule}  {source}  ({error})")
        failures += 1
        continue
    print(f"{'OK' if found else 'NOT FOUND':<12} {rule}  {source}")
    failures += not found
print(f"{len(rule_ids)} rules, {len(rows)} rows, {len(cache)} sources read, {failures} problems")
sys.exit(1 if failures else 0)
