# Compose TV Template

A template for an Android TV app in Kotlin and [Jetpack Compose for TV](https://developer.android.com/training/tv/get-started/create). It includes one sample feature with tests: a row of cards that opens a details screen.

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

## Run the checks

```bash
./gradlew spotlessCheck   # formatting (fix with spotlessApply)
./gradlew detekt          # static analysis
./gradlew lint            # Android lint
./gradlew test            # ViewModel and Robolectric UI tests
./gradlew assembleDebug assembleRelease
./gradlew connectedDebugAndroidTest   # instrumented test, needs a running TV emulator or device
```
