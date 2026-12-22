#!/usr/bin/env node
import { execFileSync, spawnSync } from 'node:child_process';
import { cpSync, mkdtempSync, readFileSync, readdirSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, relative } from 'node:path';

const SCREENSHOT_TESTS = 'app/src/test/java/com/rasmuskard/whatwatch/ui/screenshot';
const SCREENSHOT_FILTER = 'com.rasmuskard.whatwatch.ui.screenshot.*';
const OUTPUT = 'app/build/outputs/roborazzi';
const SUMMARY = 'app/build/test-results/roborazzi/debug/results-summary.json';
const BODY = join(OUTPUT, 'comment.md');
export const MARKER = '<!-- screenshot-diff -->';
const MAX_ATTACHMENTS = 50;

export type Shot = { name: string; type: 'changed' | 'added' | 'unchanged'; images: string[] };
type Summary = { results: Record<string, string>[] };
type Pr = { number: number; baseRefName: string; headRefOid: string };

function main(): void {
  const pr = JSON.parse(stdout('gh', ['pr', 'view', '--json', 'number,baseRefName,headRefOid'])) as Pr;
  const head = stdout('git', ['rev-parse', 'HEAD']);
  if (head !== pr.headRefOid || stdout('git', ['status', '--porcelain']) !== '') {
    throw new Error(`commit and push first, so the images match the PR's head ${pr.headRefOid.slice(0, 7)}`);
  }
  run('git', ['fetch', '--quiet', 'origin', pr.baseRefName]);
  const base = stdout('git', ['merge-base', `origin/${pr.baseRefName}`, 'HEAD']);

  rmSync(OUTPUT, { recursive: true, force: true });
  const before = recordAt(base);
  run('./gradlew', [':app:testDebugUnitTest', '--tests', SCREENSHOT_FILTER, '--rerun', '-Proborazzi.test.compare=true']);

  const shots = readShots(JSON.parse(readFileSync(SUMMARY, 'utf8')) as Summary, OUTPUT);
  const removed = before.filter((name) => !shots.some((shot) => shot.name === name));
  const { body, attachments } = comment(shots, removed, base, head);
  writeFileSync(BODY, body);
  replaceComment(pr.number, attachments);
  console.log(`Posted ${attachments.length} screenshots to PR #${pr.number}`);
}

/** Records the screenshots of [commit] in a temporary worktree into OUTPUT and returns their names. */
function recordAt(commit: string): string[] {
  if (stdout('git', ['ls-tree', '--name-only', commit, SCREENSHOT_TESTS]) === '') return [];
  const worktree = mkdtempSync(join(tmpdir(), 'screenshots-'));
  run('git', ['worktree', 'add', '--detach', '--quiet', worktree, commit]);
  try {
    run('./gradlew', [':app:testDebugUnitTest', '--tests', SCREENSHOT_FILTER, '--rerun', '-Proborazzi.test.record=true'], worktree);
    cpSync(join(worktree, OUTPUT), OUTPUT, { recursive: true });
  } finally {
    run('git', ['worktree', 'remove', '--force', worktree]);
  }
  return pngsIn(OUTPUT).map((file) => file.replace(/\.png$/, ''));
}

function pngsIn(dir: string): string[] {
  return readdirSync(dir, { recursive: true, encoding: 'utf8' }).filter((file) => file.endsWith('.png')).sort();
}

/** Reads Roborazzi's results summary into one shot per screenshot, named by its path under [dir] without `.png`. */
export function readShots(summary: Summary, dir: string): Shot[] {
  return summary.results
    .map((result) => {
      const golden = result.golden_file_path;
      const type = result.type as Shot['type'];
      const images = type === 'changed' ? [golden, result.actual_file_path] : type === 'added' ? [result.actual_file_path] : [golden];
      return { name: relative(dir, golden).replace(/\.png$/, ''), type, images: images.map((image) => relative(dir, image)) };
    })
    .sort((a, b) => a.name.localeCompare(b.name));
}

/**
 * Builds the PR comment: each changed shot as its before and after images side by side, each added shot as itself, and
 * removed shots by name. A shot whose images would pass GitHub's 50 attachments is listed by name only.
 */
export function comment(shots: Shot[], removed: string[], base: string, head: string): { body: string; attachments: string[] } {
  const changed = shots.filter((shot) => shot.type === 'changed');
  const added = shots.filter((shot) => shot.type === 'added');
  const attachments: string[] = [];
  const section = (title: string, list: Shot[]) =>
    list.length === 0
      ? []
      : [
          `#### ${title}`,
          ...list.map((shot) => {
            if (attachments.length + shot.images.length > MAX_ATTACHMENTS) return `- \`${shot.name}\` (past the ${MAX_ATTACHMENTS}-image limit)`;
            attachments.push(...shot.images);
            const [before, after] = shot.images;
            return after === undefined
              ? `**${shot.name}**\n\n![${shot.name}](./${before})`
              : `**${shot.name}**\n\n| Before | After |\n|---|---|\n| ![${shot.name} before](./${before}) | ![${shot.name} after](./${after}) |`;
          }),
        ];
  const lines = [
    MARKER,
    `### Screenshots: ${changed.length} changed, ${added.length} added, ${removed.length} removed, ${shots.length - changed.length - added.length} unchanged`,
    `\`${base.slice(0, 7)}\` → \`${head.slice(0, 7)}\`, rendered by \`pnpm run screenshots\`.`,
    ...section('Changed', changed),
    ...section('Added', added),
    ...(removed.length === 0 ? [] : ['#### Removed', ...removed.map((name) => `- \`${name}\``)]),
  ];
  return { body: `${lines.join('\n\n')}\n`, attachments };
}

/** Posts the comment in BODY, then deletes this user's earlier screenshot comments on the PR. */
function replaceComment(pr: number, attachments: string[]): void {
  const me = stdout('gh', ['api', 'user', '--jq', '.login']);
  const earlier = stdout('gh', ['api', '--paginate', `repos/{owner}/{repo}/issues/${pr}/comments`, '--jq', `.[] | select(.user.login == "${me}" and (.body | contains("${MARKER}"))) | .id`])
    .split('\n')
    .filter(Boolean);
  run('gh', ['pr', 'comment', String(pr), '--body-file', BODY, ...attachments.flatMap((file) => ['--attach', join(OUTPUT, file)])]);
  earlier.forEach((id) => run('gh', ['api', '--silent', '-X', 'DELETE', `repos/{owner}/{repo}/issues/comments/${id}`]));
}

function stdout(command: string, args: string[]): string {
  return execFileSync(command, args, { encoding: 'utf8' }).trim();
}

function run(command: string, args: string[], cwd?: string): void {
  const result = spawnSync(command, args, { stdio: 'inherit', cwd });
  if (result.status !== 0) throw new Error(`${command} ${args.join(' ')} failed with exit status ${result.status}`);
}

if (import.meta.main) {
  try {
    main();
  } catch (error) {
    console.error(`diff.ts: ${(error as Error).message}`);
    process.exitCode = 1;
  }
}
