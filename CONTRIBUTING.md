# Contributing

How to build, check and release what.watch. Installing it on a TV is in the [README](README.md#install-on-your-tv).

The app reads its titles, a self-hosted copy of IMDb's title data, from `https://api.rkard.ee`.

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

After a UI change, re-record the demo at the top of the [README](README.md) with `npm run demo`, which needs [ffmpeg](https://ffmpeg.org). It writes `build/demo.mp4`. Edit the README on GitHub and drag the file in to replace the video link.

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

**Keep the APK's name `app-release.apk`.** The Downloader code in the [install steps](README.md#install-on-your-tv) opens `https://github.com/RasmusKard/jetpack-what-watch/releases/latest/download/app-release.apk`, which serves the asset of that name from the latest release.

Release builds ask GitHub for its releases when the app starts and offer [the update](README.md#updates) when one is newer than the installed version. Debug builds check only when built with `-PreleasesUrl=<releases API URL>`, such as `https://api.github.com/repos/RasmusKard/jetpack-what-watch/releases`.

Local and CI builds without a tag are version `0.0.0`, code 1, and unsigned unless `SIGNING_KEYSTORE_PATH`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD` are set.
