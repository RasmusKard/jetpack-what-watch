#!/usr/bin/env node
import { spawnSync } from 'node:child_process';
import { mkdirSync, readFileSync, readdirSync, rmSync, rmdirSync, writeFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';

const usage = `Compile, format-check, lint and test the Kotlin snippets of a skill's examples file.

Usage: node check-snippets.ts <repo root> <examples.md> [app package]

Writes the snippets into scratch files under app/src, runs Gradle in the repo,
then deletes the scratch files whatever the outcome. Blocks containing "@Test"
go to the unit test source set.`;

const [repoArg, examplesPath, appPackage = 'com.example.tv'] = process.argv.slice(2);
if (!repoArg || !examplesPath) {
  console.error(usage);
  process.exit(1);
}
const repo = resolve(repoArg);
if (repo.includes('/.claude/worktrees/')) {
  console.error('refusing to run Gradle inside .claude/worktrees');
  process.exit(1);
}

const blocks = [...readFileSync(examplesPath, 'utf8').matchAll(/```kotlin\n([\s\S]*?)```/g)].map((match) => match[1]);
const appImports = [`import ${appPackage}.R`, `import ${appPackage}.ui.WhileUiSubscribed`];
const scratchPackage = `${appPackage}.skillscratch`;
const packageDir = scratchPackage.replaceAll('.', '/');
const mainChunks = blocks.filter((block) => !block.includes('@Test'));
const testChunks = blocks.filter((block) => block.includes('@Test'));
const testClass = /class (\w+)/.exec(testChunks.join(''))?.[1] ?? 'SkillSnippetsTest';
console.log(`${mainChunks.length} main snippets, ${testChunks.length} test snippets`);

const scratch = [
  { path: join(repo, `app/src/main/java/${packageDir}/SkillSnippets.kt`), chunks: mainChunks, imports: appImports },
  { path: join(repo, `app/src/test/java/${packageDir}/${testClass}.kt`), chunks: testChunks, imports: [] },
].filter(({ chunks }) => chunks.length);
const gradleArgs = ['--console=plain', '--continue', ':app:compileDebugKotlin', 'spotlessCheck', 'detekt'];
if (testChunks.length) gradleArgs.push(':app:testDebugUnitTest', '--tests', `${scratchPackage}.*`);

let status: number;
try {
  for (const { path, chunks, imports } of scratch) {
    mkdirSync(dirname(path), { recursive: true });
    writeFileSync(path, scratchSource(chunks, imports, scratchPackage));
  }
  status = spawnSync('./gradlew', gradleArgs, { cwd: repo, stdio: 'inherit' }).status ?? 1;
} finally {
  for (const { path } of scratch) {
    rmSync(path, { force: true });
    for (let parent = dirname(path); parent !== repo && readdirSync(parent).length === 0; parent = dirname(parent)) {
      rmdirSync(parent);
    }
  }
}

const gitStatus = spawnSync('git', ['status', '--short', '--', 'app'], { cwd: repo, encoding: 'utf8' }).stdout;
console.log('git status app/:', gitStatus.trim() || 'clean');
process.exit(status);

function scratchSource(chunks: string[], extraImports: string[], packageName: string): string {
  const imports = new Set(extraImports);
  const bodies = chunks.map((chunk) => {
    const lines = chunk.split(/\r?\n/);
    for (const line of lines) if (line.startsWith('import ')) imports.add(line);
    return lines
      .filter((line) => !line.startsWith('import '))
      .join('\n')
      .trim();
  });
  return `package ${packageName}\n\n${[...imports].sort().join('\n')}\n\n${bodies.join('\n\n')}\n`;
}
