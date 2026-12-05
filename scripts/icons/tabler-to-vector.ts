#!/usr/bin/env node
import assert from 'node:assert/strict';
import { readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

const strokeWidth = '2.5';
const drawables = fileURLToPath(new URL('../../app/src/main/res/drawable', import.meta.url));

const icons: Record<string, string> = {
  ic_filter_rating: 'star',
  ic_filter_year: 'calendar',
  ic_filter_votes: 'users',
  ic_filter_movies: 'movie',
  ic_filter_shows: 'device-tv',
  ic_filter_any_genre: 'category',
  ic_fact_runtime: 'clock',
  ic_genre_action: 'bolt',
  ic_genre_adventure: 'compass',
  ic_genre_animation: 'palette',
  ic_genre_biography: 'user-circle',
  ic_genre_comedy: 'mood-happy',
  ic_genre_crime: 'fingerprint',
  ic_genre_documentary: 'camera',
  ic_genre_drama: 'theater',
  ic_genre_family: 'home-heart',
  ic_genre_fantasy: 'wand',
  ic_genre_film_noir: 'spy',
  ic_genre_game_show: 'trophy',
  ic_genre_history: 'hourglass',
  ic_genre_horror: 'ghost',
  ic_genre_music: 'music',
  ic_genre_musical: 'microphone-2',
  ic_genre_mystery: 'zoom-question',
  ic_genre_news: 'news',
  ic_genre_reality_tv: 'eye',
  ic_genre_romance: 'heart',
  ic_genre_sci_fi: 'rocket',
  ic_genre_short: 'stopwatch',
  ic_genre_sport: 'ball-football',
  ic_genre_talk_show: 'messages',
  ic_genre_thriller: 'heartbeat',
  ic_genre_war: 'swords',
  ic_genre_western: 'cactus',
  ic_roll_die: 'dice-5',
  ic_settings: 'settings',
};

const box = 'M0 0h24v24H0z';

const outline = process.argv[2];
if (!outline) {
  console.error('Usage: node scripts/icons/tabler-to-vector.ts <path to @tabler/icons>/icons/outline');
  process.exit(1);
}
assert.equal(new Set(Object.values(icons)).size, Object.keys(icons).length, 'two names share a Tabler icon');
for (const [name, tabler] of Object.entries(icons)) {
  writeFileSync(join(drawables, `${name}.xml`), vector(pathData(join(outline, `${tabler}.svg`))));
}
const stale = readdirSync(drawables).filter(
  (file) => file.startsWith('ic_') && file.endsWith('.xml') && !Object.hasOwn(icons, file.slice(0, -4)),
);
assert.deepEqual(stale, [], `drawables not in icons: ${stale.sort().join(', ')}`);

function pathData(svgFile: string): string[] {
  const children = /<svg\b[^>]*>([\s\S]*)<\/svg>/.exec(readFileSync(svgFile, 'utf8'))?.[1];
  assert(children !== undefined, `${svgFile}: no <svg> element`);
  const paths: string[] = [];
  for (const element of children.split(/(?<=>)/).map((text) => text.trim()).filter(Boolean)) {
    const d = /^<path\b[^>]*?\sd="([^"]*)"[^>]*\/>$/.exec(element)?.[1];
    assert(d !== undefined, `${svgFile}: unexpected ${element}`);
    if (d !== box) paths.push(d);
  }
  return paths;
}

function vector(paths: string[]): string {
  const body = paths
    .map(
      (d) => `    <path
        android:pathData="${d}"
        android:strokeColor="#FF000000"
        android:strokeWidth="${strokeWidth}"
        android:strokeLineCap="round"
        android:strokeLineJoin="round" />
`,
    )
    .join('');
  return `<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
${body}</vector>
`;
}
