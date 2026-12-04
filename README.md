# what.watch

An Android TV app that ends the "what do we watch tonight" scroll. Set filters on a self-hosted copy of IMDb's title data, then roll one random matching title at a time with the remote. Titles come from `https://api.rkard.ee`.

Early development. What works:

- **Filters screen**: movies, TV shows or both, rating range, year range, fewest votes, genres to include or exclude. The panel on the right holds Roll, Presets and Reset filters.
- **Presets**: save the current filters as a numbered preset. Presets stay on the device across restarts.
- **Result screen**: poster, facts and plot, Roll again, Watch trailer when the title has a YouTube trailer, Open in Plex when Plex has a link. Left and right step through the titles rolled since leaving the filters. Back returns to the filters as you left them.
- **Seen history**: each shown title is recorded per device on the title server, so later rolls leave it out, also after a restart.

## Stack

| Area | Choice |
|---|---|
| UI | [Compose for TV](https://developer.android.com/design/ui/tv) (`androidx.tv:tv-material`), dark theme [generated from seed colours](#change-the-colour-scheme) |
| Navigation | [Navigation 3](https://developer.android.com/guide/navigation/navigation-3) with typed routes |
| Dependency injection | [Hilt](https://developer.android.com/training/dependency-injection/hilt-android) |
| Images | [Coil](https://coil-kt.github.io/coil/) |
| Tests | Compose UI tests on [Robolectric](https://developer.android.com/training/testing/local-tests/robolectric); one instrumented test with [Hilt testing](https://developer.android.com/training/dependency-injection/hilt-testing) |
| Code style | [Spotless](https://github.com/diffplug/spotless) with [ktfmt](https://github.com/facebook/ktfmt), [detekt](https://detekt.dev/) with the [Compose rules](https://mrmans0n.github.io/compose-rules/) |
| Scripts | TypeScript run directly by Node.js (version in [`.node-version`](.node-version)), type-checked by `tsc`. `npm ci` installs their dependencies. |
| CI | [`ci.yml`](.github/workflows/ci.yml), and [`release.yml`](.github/workflows/release.yml) for [version tags](#release-a-version) |

Versions are in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Build and run

Needs a JDK and the Android SDK. Connect a TV with `adb`, or [borrow an emulator](#borrow-an-emulator) and set `ANDROID_SERIAL`, then:

```bash
./gradlew installDebug
adb shell monkey -p com.rasmuskard.whatwatch -c android.intent.category.LEANBACK_LAUNCHER 1
```

## Debug specimens

Debug builds include screens that show one part of the UI in every state, reachable with the remote. They read the theme at run time, so a changed token shows after the next install. What each theme token is for is in the [theme reference](docs/theme.md).

Open one with:

```bash
adb shell am start -n com.rasmuskard.whatwatch/.ui.specimen.<Activity>
```

| Activity | Shows |
|---|---|
| `ThemeSpecimenActivity` | Every colour role, text style, shape and spacing step by name, and the TV safe area edge |
| `ComponentSpecimenActivity` | Each component in each state |
| `TitleTextSpecimenActivity` | A rolled title's name, facts, genres and plot, for a short, usual and long name and a title with no runtime, plot or genres |
| `PosterSpecimenActivity` | A loaded poster, one with no URL and one whose image fails. The sample is bundled, so it needs no network. |
| `GenrePickerSpecimenActivity` | The genre filter with all 27 genres off. Centre opens the dialog. |
| `VotesSliderSpecimenActivity` | A 0 to 200 000 votes slider in steps of 5 000. Holding left or right keeps stepping. |
| `RangeControlSpecimenActivity` | The rating and year ranges. Centre opens the wheels. |
| `IconSpecimenActivity` | The six filter icons and each genre's icon beside its name |
| `PresetNameSpecimenActivity` | Each reference preset's name in a button as wide as the filters panel |
| `TrailerSpecimenActivity` | The trailer player for the URL in the `url` string extra (`--es url <url>`) |

## Borrow an emulator

`scripts/device/pool.ts` lends `tv-api36` emulators to one holder at a time. Each runs read-only on its own port and keeps running after it is handed back, so only the first borrow waits for a boot. All worktrees share the same leases.

**A `tv-api36` emulator started without `-read-only` stops the pool from booting its own.** Stop it first.

Run one command, with `ANDROID_SERIAL` set and the lease renewed until it exits:

```bash
node scripts/device/pool.ts run -- adb shell getprop ro.build.version.release
```

For a session over several commands:

```bash
node scripts/device/pool.ts acquire          # prints {"serial": ..., "token": ..., "expires": ...}
export ANDROID_SERIAL=<serial>
node scripts/device/pool.ts renew <token>    # before it expires
node scripts/device/pool.ts release <token>
```

- A borrowed emulator starts without the app. Install your build first; `presses.ts` and `connectedDebugAndroidTest` do it for you.
- If `renew` reports the lease lost, someone else may hold the emulator now. Stop using it and acquire a new one.
- `status` lists emulators and holders, `stop` stops every unheld one, `--help` lists the rest.

## Review the UI press by press

`scripts/review/presses.ts` presses remote keys on a borrowed emulator and saves what the viewer sees after each press. It opens the theme specimen unless you name another activity; `--help` lists presses and options.

```bash
node scripts/device/pool.ts run -- node scripts/review/presses.ts right right center down
```

## Change the colour scheme

[`Color.kt`](app/src/main/java/com/rasmuskard/whatwatch/ui/theme/Color.kt) is generated by [`material-color-utilities`](https://github.com/material-foundation/material-color-utilities) from `seeds` in [`scripts/theme/scheme.ts`](scripts/theme/scheme.ts):

| Seed | Sets |
|---|---|
| `primary` (required) | The source colour, as in the [Material Theme Builder](https://material-foundation.github.io/material-theme-builder/) with default settings. Palettes without a seed derive from it. |
| `secondary` | Hue and chroma of the secondary roles |
| `tertiary` | Hue and chroma of the tertiary roles |
| `neutral` | Hue and chroma of background, surfaces, borders and their text |

`roleOverrides` in the same file sets `border` to neutral tone 65 instead of Material's 60, so an unfocused control's outline stays distinct from its fill.

After editing, regenerate:

```bash
npm ci
npm run theme
```

## Third-party assets

Licence texts ship in the app under `app/src/main/assets/licenses/`.

| Asset | Licence | Notes |
|---|---|---|
| [Atkinson Hyperlegible Next](https://github.com/googlefonts/atkinson-hyperlegible-next) font, in `res/font` | SIL OFL 1.1 | |
| [Tabler Icons](https://tabler.io/icons), outline style | MIT | Drawn with a 2.5 stroke instead of 2 to hold up beside 16 sp text. Regenerate below. |
| [android-youtube-player](https://github.com/PierfrancescoSoffritti/android-youtube-player) | MIT | Plays trailers in the app |
| [TMDB](https://www.themoviedb.org/) posters and logo | [TMDB API terms](https://www.themoviedb.org/api-terms-of-use) | See below |

`scripts/icons/tabler-to-vector.ts` maps each `ic_*` drawable to its Tabler icon and rewrites the drawables from an unpacked [`@tabler/icons`](https://www.npmjs.com/package/@tabler/icons) package. The current ones come from 3.53.0:

```bash
node scripts/icons/tabler-to-vector.ts <path to @tabler/icons>/icons/outline
```

The `Poster` component draws the TMDB logo under every poster, so no screen can leave it out. Screen readers name it "Poster from TMDB". **The app omits the "not endorsed by TMDB" notice that section 3 of the terms asks for: the owner decided the logo is enough.** `res/drawable/tmdb_logo.xml` is the unchanged "Alt short" logo from TMDB's [logos page](https://www.themoviedb.org/about/logos-attribution).

## Run the checks

CI runs the same:

```bash
./gradlew spotlessCheck detekt lint test assembleRelease
npm ci
npm run check
```

- `spotlessCheck` fails on formatting; fix with `./gradlew spotlessApply`.
- `assembleRelease` builds with R8 and resource shrinking.
- `npm run check` type-checks the scripts in `scripts` and `.claude/skills` and runs their tests, none of which need an emulator.

The instrumented test needs one:

```bash
node scripts/device/pool.ts run -- ./gradlew connectedDebugAndroidTest
```

## Release a version

Push a tag `vX.Y.Z`:

```bash
git tag v0.1.0
git push origin v0.1.0
```

The [release workflow](.github/workflows/release.yml) runs the checks, builds the APK signed and versioned from the tag, and publishes a GitHub release with the APK and notes from the merged PRs. X, Y and Z must each be 0 to 999, since the version code is `X * 1 000 000 + Y * 1 000 + Z`.

It needs these repository secrets (`gh secret set`), with the key under the alias `release`. If one is missing, the release fails without publishing.

| Secret | Holds |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | The keystore file, base64-encoded |
| `SIGNING_STORE_PASSWORD` | The keystore password |
| `SIGNING_KEY_PASSWORD` | The key password |

**Back up the keystore.** Without it, installed apps can't update to a new version, and every device gets a new seen history, because `ANDROID_ID` depends on the signing key.

Local and CI builds without a tag are version `0.0.0`, code 1, and unsigned unless `SIGNING_KEYSTORE_PATH`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD` are set.
