#!/usr/bin/env node
import { execFileSync } from 'node:child_process';

const RECORDING = 'app/build/outputs/roborazzi/demo.png';
const OUTPUT = 'docs/demo.gif';
const WIDTH = 1920;
const FPS = 25;

function main(): void {
  run('./gradlew', [':app:testDebugUnitTest', '-Pdemo', '--tests', 'com.rasmuskard.whatwatch.DemoVideoTest', '--rerun']);
  run('ffmpeg', ['-v', 'error', '-y', '-i', RECORDING, '-vf', encodeFilter(), '-loop', '0', OUTPUT]);
  console.log(`Wrote ${OUTPUT}`);
}

function encodeFilter(): string {
  const palette = 'split[a][b];[a]palettegen=stats_mode=diff[p];[b][p]paletteuse=dither=sierra2_4a:diff_mode=rectangle';
  return `fps=${FPS},scale=${WIDTH}:-1:flags=lanczos,${palette}`;
}

function run(command: string, args: string[]): void {
  execFileSync(command, args, { stdio: 'inherit' });
}

main();
