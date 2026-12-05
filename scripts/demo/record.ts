#!/usr/bin/env node
import { execFileSync } from 'node:child_process';
import { mkdirSync } from 'node:fs';
import { dirname } from 'node:path';

const RECORDING = 'app/build/outputs/roborazzi/demo.png';
const OUTPUT = 'build/demo.mp4';

function main(): void {
  run('./gradlew', [':app:testDebugUnitTest', '-Pdemo', '--tests', 'com.rasmuskard.whatwatch.DemoVideoTest', '--rerun']);
  mkdirSync(dirname(OUTPUT), { recursive: true });
  run('ffmpeg', [
    '-v', 'error', '-y', '-i', RECORDING,
    '-vf', 'format=yuv420p', '-c:v', 'libx264', '-preset', 'veryslow', '-crf', '18', '-tune', 'animation',
    '-movflags', '+faststart', OUTPUT,
  ]);
  console.log(`Wrote ${OUTPUT}`);
}

function run(command: string, args: string[]): void {
  execFileSync(command, args, { stdio: 'inherit' });
}

main();
