#!/usr/bin/env python3
"""Compile, format-check, lint and test the Kotlin snippets of a skill's examples file.

Usage: check_snippets.py <repo root> <examples.md> [app package]

Writes the snippets into scratch files under app/src, runs Gradle in the repo,
then deletes the scratch files whatever the outcome. Blocks containing "@Test"
go to the unit test source set.
"""
import pathlib
import re
import subprocess
import sys

repo = pathlib.Path(sys.argv[1]).resolve()
examples = pathlib.Path(sys.argv[2]).read_text()
app_package = sys.argv[3] if len(sys.argv) > 3 else "com.example.tv"
if "/.claude/worktrees/" in str(repo):
    sys.exit("refusing to run Gradle inside .claude/worktrees")

blocks = re.findall(r"```kotlin\n(.*?)```", examples, flags=re.S)
app_imports = [f"import {app_package}.R", f"import {app_package}.ui.WhileUiSubscribed"]


def scratch_source(chunks, extra_imports, package):
    imports, bodies = set(extra_imports), []
    for chunk in chunks:
        lines = chunk.splitlines()
        imports.update(l for l in lines if l.startswith("import "))
        bodies.append("\n".join(l for l in lines if not l.startswith("import ")).strip())
    return f"package {package}\n\n" + "\n".join(sorted(imports)) + "\n\n" + "\n\n".join(bodies) + "\n"


package = f"{app_package}.skillscratch"
package_dir = package.replace(".", "/")
main_file = repo / f"app/src/main/java/{package_dir}/SkillSnippets.kt"
main_chunks = [b for b in blocks if "@Test" not in b]
test_chunks = [b for b in blocks if "@Test" in b]
test_class = (re.findall(r"class (\w+)", "".join(test_chunks)) or ["SkillSnippetsTest"])[0]
test_file = repo / f"app/src/test/java/{package_dir}/{test_class}.kt"
print(f"{len(main_chunks)} main snippets, {len(test_chunks)} test snippets")

scratch = [(main_file, main_chunks, app_imports), (test_file, test_chunks, [])]
scratch = [entry for entry in scratch if entry[1]]
cmd = ["./gradlew", "--console=plain", "--continue", ":app:compileDebugKotlin", "spotlessCheck", "detekt"]
if test_chunks:
    cmd += [":app:testDebugUnitTest", "--tests", f"{package}.*"]

try:
    for path, chunks, extra in scratch:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(scratch_source(chunks, extra, package))
    result = subprocess.run(cmd, cwd=repo)
finally:
    for path, _, _ in scratch:
        path.unlink(missing_ok=True)
        for parent in path.parents:
            if parent == repo or any(parent.iterdir()):
                break
            parent.rmdir()

status = subprocess.run(["git", "status", "--short", "--", "app"], cwd=repo, capture_output=True, text=True).stdout
print("git status app/:", status.strip() or "clean")
sys.exit(result.returncode)
