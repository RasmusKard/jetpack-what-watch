#!/usr/bin/env node
import { execFileSync } from 'node:child_process';
import { mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, resolve } from 'node:path';

const usage = `Render a Claude Design canvas board to a 960 × 540 PNG, to set beside a screenshot of the app.

Usage: node scripts/design/render-board.ts <Board.dc.html> [out.png]

The board is a file from a design canvas artifact, read with the claude-artifacts tools. The PNG is
written beside it unless out.png is given. Needs Google Chrome; set CHROME to its binary if it is
not at the macOS default. The board's fonts load from Google Fonts, so it needs the network.`;

const defaultChrome = '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome';

if (import.meta.main) {
  const [board, out] = process.argv.slice(2);
  if (!board || board.startsWith('-')) {
    console.error(usage);
    process.exit(1);
  }
  main(resolve(board), resolve(out ?? board.replace(/(\.dc)?\.html$/, '.png')));
}

function main(board: string, out: string): void {
  const folder = mkdtempSync(join(tmpdir(), 'board-'));
  try {
    const page = join(folder, 'board.html');
    writeFileSync(page, standalone(readFileSync(board, 'utf8')));
    execFileSync(
      process.env.CHROME ?? defaultChrome,
      ['--headless=new', '--hide-scrollbars', '--window-size=960,540', `--screenshot=${out}`, '--virtual-time-budget=5000', `file://${page}`],
      { stdio: 'ignore' },
    );
  } finally {
    rmSync(folder, { recursive: true, force: true });
  }
  console.log(out);
}

/** The board as a plain page: without the canvas runtime script and its wrapper elements. */
export function standalone(board: string): string {
  return board.replace(/<script src="\.\/support\.js"><\/script>/g, '').replace(/<\/?(x-dc|helmet)>/g, '');
}
