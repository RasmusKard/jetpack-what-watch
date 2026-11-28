# what.watch

An Android TV app that ends the "what do we watch tonight" scroll. You set filters on a self-hosted copy of IMDb's title data, then roll one random title at a time with the remote. It is built in Kotlin with [Jetpack Compose for TV](https://developer.android.com/training/tv/get-started/create) and reads titles from `https://api.rkard.ee`.

The app is in early development: its one screen shows the app name.

## Stack

| Area | Choice |
|---|---|
| UI | [Compose for TV](https://developer.android.com/design/ui/tv) (`androidx.tv:tv-material`), dark theme [generated from a seed colour](#change-the-colour-scheme) |
| Navigation | [Navigation 3](https://developer.android.com/guide/navigation/navigation-3) with typed routes |
| Dependency injection | [Hilt](https://developer.android.com/training/dependency-injection/hilt-android) |
| Image loading | [Coil](https://coil-kt.github.io/coil/), not used by any screen yet |
| Unit tests | [Compose UI tests](https://developer.android.com/develop/ui/compose/testing) on [Robolectric](https://developer.android.com/training/testing/local-tests/robolectric) |
| Instrumented test | [Hilt testing](https://developer.android.com/training/dependency-injection/hilt-testing) |
| Code style | [Spotless](https://github.com/diffplug/spotless) with [ktfmt](https://github.com/facebook/ktfmt), [detekt](https://detekt.dev/) with the [Compose rules](https://mrmans0n.github.io/compose-rules/) |
| Release build | [R8 and resource shrinking](https://developer.android.com/topic/performance/app-optimization/enable-app-optimization) |
| CI | [GitHub Actions](.github/workflows/ci.yml) |

Versions are in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Build and run

You need a JDK and the Android SDK. Start an Android TV emulator or connect a TV with `adb`, then:

```bash
./gradlew installDebug
adb shell monkey -p com.rasmuskard.whatwatch -c android.intent.category.LEANBACK_LAUNCHER 1
```

The app appears on the TV home screen as what.watch.

## See the theme

Debug builds contain a theme specimen: one screen with every colour role, text style, shape and spacing step of the current theme by name, and a line at the edge of the TV safe area. It reads the theme at run time, so a changed token shows after the next install. After `./gradlew installDebug`, open it with:

```bash
adb shell am start -n com.rasmuskard.whatwatch/.ui.specimen.ThemeSpecimenActivity
```

## Change the colour scheme

`app/src/main/java/com/rasmuskard/whatwatch/ui/theme/Color.kt` is generated: do not edit it by hand. Every colour in it is derived from one seed colour by Google's [`material-color-utilities`](https://github.com/material-foundation/material-color-utilities), with the same settings as the [Material Theme Builder](https://material-foundation.github.io/material-theme-builder/) defaults. To change the scheme, set `seed` in [`scripts/theme/scheme.mjs`](scripts/theme/scheme.mjs), then run this with Node.js 22.15 or later:

```bash
npm --prefix scripts/theme ci
npm --prefix scripts/theme run generate
```

## Run the checks

CI runs the same commands:

```bash
./gradlew spotlessCheck detekt lint test assembleRelease
npm --prefix scripts/theme ci
npm --prefix scripts/theme test
```

| Task | Checks |
|---|---|
| `spotlessCheck` | Formatting. Fix with `./gradlew spotlessApply`. |
| `detekt` | Static analysis |
| `lint` | Android lint |
| `test` | Robolectric UI tests |
| `assembleRelease` | The R8-shrunk release build |
| `npm test` | `Color.kt` matches its generator, and the generator matches a Theme Builder export |

The instrumented test needs a running TV emulator or device:

```bash
./gradlew connectedDebugAndroidTest
```
