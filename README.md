# what.watch

An Android TV app that ends the "what do we watch tonight" scroll. You set filters on a self-hosted copy of IMDb's title data, then roll one random title at a time with the remote. It is built in Kotlin with [Jetpack Compose for TV](https://developer.android.com/training/tv/get-started/create) and reads titles from `https://api.rkard.ee`.

The app is in early development. It opens on the filters screen, where you choose movies, TV shows or both, a rating range, a year range, the fewest votes a title may have, and genres to include or exclude. A panel on the right holds Roll, Presets and Reset filters, and right on a filter moves to Roll. Behind the panel, a dimmed wall of posters fills the right half of the screen; until the title server serves the wall's image, placeholder posters stand in for it. Roll opens the result screen with a random title that matches: its poster, facts and plot, Roll again for another, Watch trailer when the title has a YouTube trailer, and Open in Plex when Plex has a link for it. Left and right step back and forward through the titles rolled since you came from the filters, and an arrow at the side of the screen shows when there are more that way. Each title it shows is recorded for this device, so later rolls leave it out, including after a restart; this needs the title server. Back returns to the filters as you left them. You can save the current filters as a numbered preset and load it again later; presets stay on the device across app restarts.

## Stack

| Area | Choice |
|---|---|
| UI | [Compose for TV](https://developer.android.com/design/ui/tv) (`androidx.tv:tv-material`), dark theme with colours [generated from seed colours](#change-the-colour-scheme), set in [Atkinson Hyperlegible Next](https://github.com/googlefonts/atkinson-hyperlegible-next) |
| Navigation | [Navigation 3](https://developer.android.com/guide/navigation/navigation-3) with typed routes |
| Dependency injection | [Hilt](https://developer.android.com/training/dependency-injection/hilt-android) |
| Image loading | [Coil](https://coil-kt.github.io/coil/), for posters |
| Unit tests | [Compose UI tests](https://developer.android.com/develop/ui/compose/testing) on [Robolectric](https://developer.android.com/training/testing/local-tests/robolectric) |
| Instrumented test | [Hilt testing](https://developer.android.com/training/dependency-injection/hilt-testing) |
| Code style | [Spotless](https://github.com/diffplug/spotless) with [ktfmt](https://github.com/facebook/ktfmt), [detekt](https://detekt.dev/) with the [Compose rules](https://mrmans0n.github.io/compose-rules/) |
| Release build | [R8 and resource shrinking](https://developer.android.com/topic/performance/app-optimization/enable-app-optimization) |
| Scripts | TypeScript, run by [Node.js](https://nodejs.org/) as it is (the version in [`.node-version`](.node-version)) and type-checked by `tsc`. `npm ci` installs what they need. |
| CI | [GitHub Actions](.github/workflows/ci.yml), and a [release workflow](.github/workflows/release.yml) for [version tags](#release-a-version) |

Versions are in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Build and run

You need a JDK and the Android SDK. Connect a TV with `adb`, or [borrow an emulator](#borrow-an-emulator) and set `ANDROID_SERIAL` to it, then:

```bash
./gradlew installDebug
adb shell monkey -p com.rasmuskard.whatwatch -c android.intent.category.LEANBACK_LAUNCHER 1
```

The app appears on the TV home screen as what.watch.

## See the theme

What each colour role, text style, spacing step and shape is for is in the [theme reference](docs/theme.md).

Debug builds contain a theme specimen: one screen with every colour role, text style, shape and spacing step of the current theme by name, and a line at the edge of the TV safe area. It reads the theme at run time, so a changed token shows after the next install. After `./gradlew installDebug`, open it with:

```bash
adb shell am start -n com.rasmuskard.whatwatch/.ui.specimen.ThemeSpecimenActivity
```

A second debug screen, the component specimen, shows each component in each of its states, so you can reach every state with the remote. Open it with:

```bash
adb shell am start -n com.rasmuskard.whatwatch/.ui.specimen.ComponentSpecimenActivity
```

The title text specimen shows how a rolled title's name, facts, genres and plot read: a title with a short, a usual and a long name, and one with no runtime, plot or genres. The buttons along the top switch between them. Open it with:

```bash
adb shell am start -n com.rasmuskard.whatwatch/.ui.specimen.TitleTextSpecimenActivity
```

The poster specimen shows a loaded poster, a poster with no URL and a poster whose image fails to load. The loaded sample is NASA's public-domain photo [AS11-40-5903](https://commons.wikimedia.org/wiki/File:Aldrin_Apollo_11_original.jpg), bundled in the debug build, so the screen needs no network. Open it with:

```bash
adb shell am start -n com.rasmuskard.whatwatch/.ui.specimen.PosterSpecimenActivity
```

The genre picker specimen shows the genre filter between two buttons, with the API's 27 genres all off. A centre press opens the genre dialog. Open it with:

```bash
adb shell am start -n com.rasmuskard.whatwatch/.ui.specimen.GenrePickerSpecimenActivity
```

The votes slider specimen shows one slider from 0 to 200 000 votes in steps of 5 000, between two buttons. While it has focus, left and right change the value by one step, and a held key keeps stepping. Open it with:

```bash
adb shell am start -n com.rasmuskard.whatwatch/.ui.specimen.VotesSliderSpecimenActivity
```

The range control specimen shows a rating range and a year range, one above the other. A centre press opens the wheels for the focused range. Open it with:

```bash
adb shell am start -n com.rasmuskard.whatwatch/.ui.specimen.RangeControlSpecimenActivity
```

The icon specimen shows the six filter icons and the icon of each of the API's 27 genres, each beside its name at text size. Open it with:

```bash
adb shell am start -n com.rasmuskard.whatwatch/.ui.specimen.IconSpecimenActivity
```

## Borrow an emulator

Scripts, agents and people that need an Android TV emulator borrow one from `scripts/device/pool.ts`. It lends `tv-api36` emulators to one holder at a time, starts each read-only on its own port so several run at once, and keeps it running after it is handed back, so only the first borrow waits for a boot. Every worktree of the repository shares the same leases.

A `tv-api36` emulator started some other way, without `-read-only`, stops the pool from booting its own. Stop it first.

To run one command on a borrowed emulator:

```bash
node scripts/device/pool.ts run -- adb shell getprop ro.build.version.release
```

`run` sets `ANDROID_SERIAL` to the emulator, which `adb` and Gradle use, renews the lease while the command runs, and hands the emulator back when the command exits.

For a session that spans several commands, take a lease, renew it before it expires, and release it when you are done:

```bash
node scripts/device/pool.ts acquire          # prints {"serial": ..., "token": ..., "expires": ...}
export ANDROID_SERIAL=<serial>
node scripts/device/pool.ts renew <token>
node scripts/device/pool.ts release <token>
```

Each borrow starts without the app installed, so install your own build first; `presses.ts` and `connectedDebugAndroidTest` already do.

If `renew` reports the lease lost, it expired and the emulator may belong to someone else: stop using it and acquire a new one.

`status` shows each emulator and who holds it, and `stop` stops every emulator that nobody holds. `node scripts/device/pool.ts --help` lists the options.

## Review the UI press by press

`scripts/review/presses.ts` presses remote keys on a borrowed emulator and saves what the viewer sees after each press. It opens the theme specimen unless you name another activity:

```bash
node scripts/device/pool.ts run -- node scripts/review/presses.ts right right center down
```

`node scripts/review/presses.ts --help` lists the presses and options.

## Change the colour scheme

`app/src/main/java/com/rasmuskard/whatwatch/ui/theme/Color.kt` is generated by Google's [`material-color-utilities`](https://github.com/material-foundation/material-color-utilities) from the seed colours in `seeds` in [`scripts/theme/scheme.ts`](scripts/theme/scheme.ts):

| Seed | Sets |
|---|---|
| `primary` (required) | The source colour of the scheme, as in the [Material Theme Builder](https://material-foundation.github.io/material-theme-builder/) with its default settings. Each palette that has no seed is derived from it. |
| `secondary` | The hue and chroma of the secondary roles. |
| `tertiary` | The hue and chroma of the tertiary roles. |
| `neutral` | The hue and chroma of the background, surfaces, borders and their text. |

One role overrides its derived value: `border` is neutral tone 65 rather than Material's 60, so an unfocused control's outline stays distinct from its fill. Change it in `roleOverrides` in the same file.

To change the scheme, edit `seeds`, then run:

```bash
npm ci
npm run theme
```

## Fonts

The app bundles [Atkinson Hyperlegible Next](https://github.com/googlefonts/atkinson-hyperlegible-next) in `app/src/main/res/font`, under the SIL Open Font License 1.1. The licence text ships in the app at `app/src/main/assets/licenses/OFL-atkinsonhyperlegiblenext.txt`.

## Icons

The filter and genre icons and Roll's die are [Tabler Icons](https://tabler.io/icons) in the outline style, under the MIT licence, drawn with a 2.5 stroke instead of Tabler's 2 so they hold up beside 16 sp text on a TV. The licence text ships in the app at `app/src/main/assets/licenses/MIT-tabler-icons.txt`. `scripts/icons/tabler-to-vector.ts` lists which Tabler icon each `ic_*` drawable is and rewrites the drawables from an unpacked [`@tabler/icons`](https://www.npmjs.com/package/@tabler/icons) package (3.53.0 gave the current ones):

```bash
node scripts/icons/tabler-to-vector.ts <path to @tabler/icons>/icons/outline
```

## Trailer player

Trailers play in the app through [android-youtube-player](https://github.com/PierfrancescoSoffritti/android-youtube-player), under the MIT licence. The licence text ships in the app at `app/src/main/assets/licenses/MIT-android-youtube-player.txt`.

## TMDB attribution

Posters come from [TMDB](https://www.themoviedb.org/). The `Poster` component draws the TMDB logo under every poster, so no screen can leave it out, and a screen reader names it "Poster from TMDB". Section 3 of the [TMDB API terms of use](https://www.themoviedb.org/api-terms-of-use) asks for both the TMDB logo and the notice "This application uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB." The app does not show that notice: the owner decided the logo is enough. `app/src/main/res/drawable/tmdb_logo.xml` is the "Alt short" logo from TMDB's [logos and attribution page](https://www.themoviedb.org/about/logos-attribution), converted from SVG to a vector drawable without changes.

## Run the checks

CI runs the same commands:

```bash
./gradlew spotlessCheck detekt lint test assembleRelease
npm ci
npm run check
```

| Task | Checks |
|---|---|
| `spotlessCheck` | Formatting. Fix with `./gradlew spotlessApply`. |
| `detekt` | Static analysis |
| `lint` | Android lint |
| `test` | Robolectric UI tests |
| `assembleRelease` | The R8-shrunk release build |
| `npm run check` | Type-checks the scripts in `scripts` and `.claude/skills`, then runs their tests: `Color.kt` matches its generator, the generator matches a Theme Builder export, the contrast ratios and the source check's quote matching are right, and the press script's own logic holds and the emulator pool's leases work, all without an emulator |

The instrumented test runs on a borrowed emulator:

```bash
node scripts/device/pool.ts run -- ./gradlew connectedDebugAndroidTest
```

## Release a version

Pushing a tag `vX.Y.Z` runs the [release workflow](.github/workflows/release.yml). It runs the checks, builds the release APK signed with the release key and versioned from the tag, and publishes a GitHub release for the tag with the APK attached and notes generated from the merged pull requests.

It needs four repository secrets, set with `gh secret set`:

| Secret | Holds |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | The release keystore file, base64-encoded |
| `SIGNING_STORE_PASSWORD` | The keystore's password |
| `SIGNING_KEY_ALIAS` | The alias of the signing key in the keystore |
| `SIGNING_KEY_PASSWORD` | The signing key's password |

If one is missing, the release fails without publishing anything.

Keep a backup of the keystore. Without it, a new version can't be signed with the same key, so installed apps can't update to it, and every device gets a new seen-history account, because `ANDROID_ID` depends on the signing key.

To release, tag the commit and push the tag:

```bash
git tag v0.1.0
git push origin v0.1.0
```

The version comes from the Gradle property `versionName`, which the workflow sets from the tag. The version code is `X * 1 000 000 + Y * 1 000 + Z`, so each of X, Y and Z must be from 0 to 999; anything else fails the build. Without the property, as in CI and local builds, the version is `0.0.0` with code 1 and the release build is unsigned unless the signing values are in the environment: `SIGNING_KEYSTORE_PATH` (the keystore file), `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD`.
