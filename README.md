# what.watch

An Android TV app that ends the "what do we watch tonight" scroll. Set filters on a self-hosted copy of IMDb's title data, then roll one random matching title at a time with the remote. Titles come from `https://api.rkard.ee`.

Early development. What works:

- **Filters screen**: movies, TV shows or both, rating range, year range, fewest votes, genres to include or exclude, side by side in one row that ends with Roll.
- **Presets**: save the current filters as a preset named by what they change. Save as preset, Reset filters and the saved presets share one row under the filters that scrolls with focus. Presets stay on the device across restarts.
- **Result screen**: poster, facts and plot, Roll again, Watch trailer when the title has a YouTube trailer, Open in Plex when Plex has a link. Up and down step through the titles rolled since leaving the filters. Back or Change filters returns to the filters as you left them.
- **Language**: English or Estonian, switched with the button at the top right of the filters screen. Until you switch, the app follows the TV's language.
- **Seen history**: each shown title is recorded per device on the title server, so later rolls leave it out, also after a restart.

## Build and run

Needs a JDK, the Android SDK and Node.js, at the version in [`.node-version`](.node-version).

```bash
npm start
```

It lists the devices `adb` sees and the emulators (AVDs) not yet running. Pick one: an AVD boots read-only, so nothing on it is kept after you close it. The debug build is then installed on it and opened.

To do the same by hand on a device `adb` already sees:

```bash
./gradlew installDebug
adb shell monkey -p com.rasmuskard.whatwatch -c android.intent.category.LEANBACK_LAUNCHER 1
```

Debug builds include [specimen screens](docs/specimens.md) that show each part of the UI in every state.

## Run the checks

CI runs the same. The scripts need Node.js, at the version in [`.node-version`](.node-version).

```bash
./gradlew spotlessCheck detekt lint test assembleRelease
npm ci
npm run check
```

- `spotlessCheck` fails on formatting; fix with `./gradlew spotlessApply`.
- `assembleRelease` builds with R8 and resource shrinking.
- `npm run check` type-checks the scripts in `scripts` and `.claude/skills` and runs their tests, none of which need an emulator.

The instrumented test needs an emulator, borrowed from the pool:

```bash
node scripts/device/pool.ts run -- ./gradlew connectedDebugAndroidTest
```

**A `tv-api36` emulator started without `-read-only` stops the pool from booting its own.** Stop it first. `node scripts/device/pool.ts --help` covers leases for longer sessions.

## Release a version

Merge the release PR. [release-please](https://github.com/googleapis/release-please) keeps it open on `main`, with the next version and `CHANGELOG.md` worked out from the Conventional Commit PR titles merged since the last release: `fix:` bumps the patch version, `feat:` the minor one, and while the version is below 1.0.0 a breaking `!` also bumps the minor one.

Merging it tags `vX.Y.Z` and creates a draft release. The [release workflow](.github/workflows/release.yml) then runs the checks, builds the APK signed and versioned from the tag, attaches it and publishes the release. X, Y and Z must each be 0 to 999, since the version code is `X * 1 000 000 + Y * 1 000 + Z`.

release-please acts as the `rkard-release-please` GitHub App, so that CI runs on its PR. The App must be installed on this repository, and the `release` environment, limited to `main`, holds its client ID as the variable `RELEASE_APP_CLIENT_ID` and its private key as the secret `RELEASE_APP_PRIVATE_KEY`.

Signing needs these repository secrets (`gh secret set`), with the key under the alias `release`. If one is missing, the release stays a draft without the APK.

| Secret | Holds |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | The keystore file, base64-encoded |
| `SIGNING_STORE_PASSWORD` | The keystore password |
| `SIGNING_KEY_PASSWORD` | The key password |

**Back up the keystore.** Without it, installed apps can't update to a new version, and every device gets a new seen history, because `ANDROID_ID` depends on the signing key.

Release builds ask GitHub for its releases when the app starts. When one is newer than the installed version, the filters screen's header shows an "Update to X.Y.Z" button. It opens What's new, the notes of every newer release, and Install update there downloads the latest release's APK and asks Android to install it:

- The first time, Android says the TV isn't allowed to install unknown apps from this source. Choose Settings and turn on the toggle for what.watch. Android then asks to update.
- Android asks "Do you want to update this app?". Cancel has the focus: press Left, then Center for Update.
- After the update the app closes. Open it again to use the new version. After the first update the TV stays on the "Install unknown apps" page; press Back or Home.

A TV gets the button only after one manual install of a version that has the updater. Debug builds check only when built with `-PreleasesUrl=<releases API URL>`, such as `https://api.github.com/repos/RasmusKard/jetpack-what-watch/releases`.

Local and CI builds without a tag are version `0.0.0`, code 1, and unsigned unless `SIGNING_KEYSTORE_PATH`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD` are set.
