# what.watch

An Android TV app that ends the "what do we watch tonight" scroll. You set filters on a self-hosted IMDb catalogue, then roll one random title at a time with the remote. It is built in Kotlin with [Jetpack Compose for TV](https://developer.android.com/training/tv/get-started/create) and reads titles from `https://api.rkard.ee`.

The app is in early development and still shows a sample row of cards.

## Stack

| Area | Choice |
|---|---|
| UI | [Compose for TV](https://developer.android.com/design/ui/tv) (`androidx.tv:tv-material`), dark theme, D-pad [focus handling](https://developer.android.com/develop/ui/compose/touch-input/focus) |
| Architecture | [UI and data layers](https://developer.android.com/topic/architecture). Each ViewModel exposes one `StateFlow` of UI state. Data sits behind a repository interface. |
| Navigation | [Navigation 3](https://developer.android.com/guide/navigation/navigation-3) with typed routes |
| Dependency injection | [Hilt](https://developer.android.com/training/dependency-injection/hilt-android) |
| Image loading | [Coil](https://coil-kt.github.io/coil/) |
| Unit tests | [kotlinx-coroutines-test](https://developer.android.com/kotlin/coroutines/test) for ViewModels, [Compose UI tests](https://developer.android.com/develop/ui/compose/testing) on [Robolectric](https://developer.android.com/training/testing/local-tests/robolectric) |
| Instrumented test | [Hilt testing](https://developer.android.com/training/dependency-injection/hilt-testing) with a fake repository |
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

## Run the checks

CI runs the same command:

```bash
./gradlew spotlessCheck detekt lint test assembleRelease
```

| Task | Checks |
|---|---|
| `spotlessCheck` | Formatting. Fix with `./gradlew spotlessApply`. |
| `detekt` | Static analysis |
| `lint` | Android lint |
| `test` | View model and Robolectric UI tests |
| `assembleRelease` | The R8-shrunk release build |

The instrumented test needs a running TV emulator or device:

```bash
./gradlew connectedDebugAndroidTest
```
