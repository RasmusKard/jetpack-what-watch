# Sources of the compose-tv rules

One row per rule and source. The quote is a sentence from the source that states the rule. `repo:e9f50b0:<path>` is a file in this repository at the template commit. `Operator decision, <date>` marks a rule the operator decided, with the decision as the quote. Run `python3 -I .claude/skills/compose-tv/scripts/check_sources.py` to fetch every source and confirm that each rule has a row and each quote is in its source.

Google's skills are at https://github.com/android/skills, commit 7f7b217, Apache-2.0. The android-skills file is at https://github.com/rcosteira79/android-skills, commit fa39ae2, MIT. This skill paraphrases them and copies no text.

| Rule | Source | Quote |
|---|---|---|
| P1 | Operator decision, 2026-11-27 | Before using an API it has not seen in this repo, the agent looks it up in current documentation. |
| P2 | https://repo1.maven.org/maven2/io/nlopez/compose/rules/detekt/0.4.28/detekt-0.4.28.jar!config/config.yml | ModifierMissing: active: true |
| P2 | https://repo1.maven.org/maven2/io/nlopez/compose/rules/detekt/0.4.28/detekt-0.4.28.jar!config/config.yml | ComposableParamOrder: active: true |
| P2 | https://repo1.maven.org/maven2/io/nlopez/compose/rules/detekt/0.4.28/detekt-0.4.28.jar!config/config.yml | RememberMissing: active: true |
| P2 | https://repo1.maven.org/maven2/io/nlopez/compose/rules/detekt/0.4.28/detekt-0.4.28.jar!config/config.yml | ViewModelForwarding: active: true |
| P2 | repo:e9f50b0:app/build.gradle.kts | detektPlugins(libs.compose.detekt.rules) |
| L1 | https://developer.android.com/training/tv/playback/compose | mixing Compose Material with Compose Material from Compose for TV can result in unexpected behavior |
| L1 | https://developer.android.com/training/tv/playback/compose | because each library has its own MaterialTheme object, there's the possibility of colors, typography, or shapes being inconsistent if both versions are used |
| L1 | https://developer.android.com/training/tv/playback/compose | it is not optimized for the unique style of interactions on Android TV |
| L1 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/tv/leanback-to-compose-tv-migration/SKILL.md | You must always use `androidx.tv.material3.*` (`androidx.tv:tv-material:1.1.0`) over mobile `androidx.compose.material3.*` |
| L2 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/tv/leanback-to-compose-tv-migration/SKILL.md | you must use standard `LazyColumn`, `LazyRow`, and `LazyVerticalGrid` from `androidx.compose.foundation.lazy` |
| L2 | https://github.com/rcosteira79/android-skills/blob/fa39ae26f224fac45b32280f66ac839ae57b4c64/plugins/android-skills/skills/compose/references/focus-navigation.md | those lazy-list APIs are deprecated and have been removed from `androidx.tv.foundation` upstream |
| L3 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/tv/leanback-to-compose-tv-migration/SKILL.md | Don't use legacy `AndroidView` wrappers to embed View-based components into Jetpack Compose screens. |
| L4 | https://developer.android.com/guide/navigation/navigation-3/save-state | Every key in the back stack must implement the NavKey interface. |
| L4 | https://developer.android.com/guide/navigation/navigation-3/save-state | your key classes and objects must be marked with the @Serializable annotation |
| L4 | https://developer.android.com/guide/navigation/navigation-3/save-state | Add rememberViewModelStoreNavEntryDecorator() to the list of entryDecorators. |
| L4 | https://developer.android.com/guide/navigation/navigation-3/naventrydecorators | you should include SaveableStateHolderNavEntryDecorator as the first decorator in your list of supplied decorators |
| L4 | https://developer.android.com/guide/navigation/navigation-3/naventrydecorators | enables a NavEntry's state to be retained through configuration changes and process death |
| L4 | repo:e9f50b0:app/src/main/java/com/example/tv/navigation/Route.kt | sealed interface Route : NavKey { |
| F1 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/tv/leanback-to-compose-tv-migration/SKILL.md | components don't receive initial focus automatically |
| F1 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/tv/leanback-to-compose-tv-migration/SKILL.md | You must assign initial focus to the primary interactive element on every screen |
| F1 | https://developer.android.com/develop/ui/compose/touch-input/focus/request-focus | To place initial focus on a specific component when a screen first appears, trigger requestFocus() inside a LaunchedEffect(Unit) |
| F2 | https://developer.android.com/develop/ui/compose/touch-input/focus/request-focus | never directly within the body of a composable function, which causes repeated execution on every recomposition |
| F2 | https://github.com/rcosteira79/android-skills/blob/fa39ae26f224fac45b32280f66ac839ae57b4c64/plugins/android-skills/skills/compose/references/focus-navigation.md | Key the effect to the condition that makes the target exist |
| F3 | https://github.com/rcosteira79/android-skills/blob/fa39ae26f224fac45b32280f66ac839ae57b4c64/plugins/android-skills/skills/compose/references/focus-navigation.md | Restore focus by stable id, not by index. |
| F3 | https://developer.android.com/develop/ui/compose/state-saving | to retain state across activity and process recreation |
| F3 | repo:e9f50b0:app/src/main/java/com/example/tv/ui/home/HomeScreen.kt | val focusTarget = items.find { it.id.value == focusedId } ?: items.firstOrNull() |
| F4 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/tv/leanback-to-compose-tv-migration/SKILL.md | you must attach **`Modifier.focusRestorer`** (with no arguments) directly to the `LazyRow` |
| F4 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/tv/leanback-to-compose-tv-migration/SKILL.md | Don't pass custom fallback `FocusRequester` lambdas in lazy containers |
| F4 | https://dl.google.com/android/maven2/androidx/compose/ui/ui-android/1.13.0/ui-android-1.13.0-sources.jar!commonMain/androidx/compose/ui/focus/FocusRequesterModifier.kt | focusRequester.focusRequesterNodes -= this |
| F4 | https://dl.google.com/android/maven2/androidx/compose/ui/ui-android/1.13.0/ui-android-1.13.0-sources.jar!commonMain/androidx/compose/ui/focus/FocusRequester.kt | if (focusRequesterNodes.isEmpty()) { println("$FocusWarning: $FocusRequesterNotInitialized") return false } |
| F4 | https://dl.google.com/android/maven2/androidx/compose/ui/ui-android/1.13.0/ui-android-1.13.0-sources.jar!commonMain/androidx/compose/ui/focus/FocusRestorer.kt | if (fallback == Cancel) cancelFocusChange() else fallback.requestFocus() |
| F4 | https://dl.google.com/android/maven2/androidx/compose/ui/ui-android/1.13.0/ui-android-1.13.0-sources.jar!commonMain/androidx/compose/ui/focus/FocusTargetNode.kt | } else if (activeNodeBefore !== activeNodeAfter && activeNodeAfter != null) { block(Redirect) } |
| F5 | https://developer.android.com/develop/ui/compose/touch-input/focus/focus-restoration | don't establish a focus boundary by default |
| F5 | https://developer.android.com/develop/ui/compose/touch-input/focus/focus-restoration | To enable focus restoration on Row or Column, combine focusGroup with focusRestorer |
| F5 | https://developer.android.com/develop/ui/compose/touch-input/focus/focus-group | Apply the focusProperties modifier to the container, and configure the onEnter callback. |
| F5 | https://developer.android.com/develop/ui/compose/touch-input/focus/focus-group | automatically act as focus groups |
| F6 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/tv/leanback-to-compose-tv-migration/SKILL.md | don't set directional overrides (`up = ...`, `down = ...`) targeting individual items inside lazy lists |
| F6 | https://dl.google.com/android/maven2/androidx/compose/ui/ui-android/1.13.0/ui-android-1.13.0-sources.jar!commonMain/androidx/compose/ui/focus/FocusRequesterModifier.kt | focusRequester.focusRequesterNodes -= this |
| F6 | https://dl.google.com/android/maven2/androidx/compose/ui/ui-android/1.13.0/ui-android-1.13.0-sources.jar!commonMain/androidx/compose/ui/focus/FocusRequester.kt | if (focusRequesterNodes.isEmpty()) { println("$FocusWarning: $FocusRequesterNotInitialized") return false } |
| F6 | https://dl.google.com/android/maven2/androidx/compose/ui/ui-android/1.13.0/ui-android-1.13.0-sources.jar!commonMain/androidx/compose/ui/focus/FocusOwnerImpl.kt | else -> return customDest.findFocusTarget(onFound) |
| F6 | https://github.com/rcosteira79/android-skills/blob/fa39ae26f224fac45b32280f66ac839ae57b4c64/plugins/android-skills/skills/compose/references/focus-navigation.md | Override **only the broken edges**; leave spatial search responsible for everything else. |
| F7 | https://developer.android.com/develop/ui/compose/touch-input/keyboard-input/commands | Return true if your app handles the key event, which stops propagation of the event. |
| F7 | https://github.com/rcosteira79/android-skills/blob/fa39ae26f224fac45b32280f66ac839ae57b4c64/plugins/android-skills/skills/compose/references/focus-navigation.md | `onPreviewKeyEvent` runs **before** children |
| F7 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/tv/leanback-to-compose-tv-migration/SKILL.md | Never use legacy Android View keycodes (`KeyEvent.KEYCODE_DPAD_LEFT` or `nativeKeyEvent.keyCode`). |
| F8 | https://dl.google.com/android/maven2/androidx/tv/tv-material/1.1.0/tv-material-1.1.0-sources.jar!androidx/tv/material3/Button.kt | scale: ButtonScale = ButtonDefaults.scale(), glow: ButtonGlow = ButtonDefaults.glow(), shape: ButtonShape = ButtonDefaults.shape(), colors: ButtonColors = ButtonDefaults.colors(), |
| F8 | https://dl.google.com/android/maven2/androidx/tv/tv-material/1.1.0/tv-material-1.1.0-sources.jar!androidx/tv/material3/ButtonDefaults.kt | @param focusedScale the scale to be used for this Button when focused |
| F8 | https://dl.google.com/android/maven2/androidx/tv/tv-material/1.1.0/tv-material-1.1.0-sources.jar!androidx/tv/material3/ButtonDefaults.kt | @param disabledScale the scale to be used for this Button when disabled |
| F8 | https://dl.google.com/android/maven2/androidx/tv/tv-material/1.1.0/tv-material-1.1.0-sources.jar!androidx/tv/material3/ButtonDefaults.kt | fun glow(glow: Glow = Glow.None, focusedGlow: Glow = glow, pressedGlow: Glow = glow) = ButtonGlow( |
| F8 | https://dl.google.com/android/maven2/androidx/tv/tv-material/1.1.0/tv-material-1.1.0-sources.jar!androidx/tv/material3/SurfaceDefaults.kt | @param disabledScale the scale to be used for this Surface when disabled |
| F8 | https://dl.google.com/android/maven2/androidx/tv/tv-material/1.1.0/tv-material-1.1.0-sources.jar!androidx/tv/material3/Card.kt | ) = CardScale(scale = scale, focusedScale = focusedScale, pressedScale = pressedScale) |
| F8 | https://developer.android.com/design/ui/tv/guides/styles/focus-system | Each state of a focusable element is configured by adjusting the following properties |
| F8 | https://github.com/rcosteira79/android-skills/blob/fa39ae26f224fac45b32280f66ac839ae57b4c64/plugins/android-skills/skills/compose/references/focus-navigation.md | already participate in focus. Add hooks only when behaviour demands it. |
| F9 | https://github.com/rcosteira79/android-skills/blob/fa39ae26f224fac45b32280f66ac839ae57b4c64/plugins/android-skills/skills/compose/references/focus-navigation.md | Don't infer focus from selection. |
| F9 | https://developer.android.com/develop/ui/compose/touch-input/focus/react-to-focus | Returns true if this composable or any of its child composables currently has focus. |
| F10 | https://developer.android.com/training/tv/get-started/navigation | It's not necessary to show a virtual back button on the screen |
| F10 | https://developer.android.com/training/tv/get-started/navigation | Avoid exit gating. Let users exit out of the app without confirmation. |
| F10 | repo:e9f50b0:app/src/main/java/com/example/tv/App.kt | onBack = { backStack.removeLastOrNull() }, |
| S1 | https://developer.android.com/topic/architecture/ui-layer | Expose the UI state in an observable data holder like StateFlow. |
| S1 | repo:e9f50b0:app/src/main/java/com/example/tv/ui/home/HomeViewModel.kt | sealed interface HomeUiState { |
| S1 | repo:e9f50b0:app/src/main/java/com/example/tv/ui/home/HomeViewModel.kt | .stateIn(viewModelScope, WhileUiSubscribed, HomeUiState.Loading) |
| S2 | https://developer.android.com/develop/ui/compose/state-hoisting | You should inject the ViewModel instance in your screen-level composables |
| S2 | https://developer.android.com/develop/ui/compose/state-hoisting | You shouldn't pass ViewModel instances down to other composables. |
| S2 | https://developer.android.com/topic/architecture/ui-layer | it's best to handle lifecycle concerns with the appropriate coroutine scope and the collectAsStateWithLifecycle API |
| S2 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/tv/leanback-to-compose-tv-migration/SKILL.md | You must name Composable screen files after the screen |
| S2 | repo:e9f50b0:app/src/main/java/com/example/tv/ui/home/HomeScreen.kt | HomeScreen(state = state, onItemClick = onItemClick, modifier = modifier) |
| S2 | repo:e9f50b0:app/src/main/java/com/example/tv/ui/home/HomeScreen.kt | private fun CatalogRow(items: List<CatalogItem>, onItemClick: (ItemId) -> Unit) { |
| S2 | repo:e9f50b0:app/src/main/java/com/example/tv/ui/home/HomeScreen.kt | internal fun HomeScreenPreview() { |
| S3 | https://developer.android.com/develop/ui/compose/state | State hoisting in Compose is a pattern of moving state to a composable's caller to make a composable stateless. |
| S3 | https://developer.android.com/develop/ui/compose/state-hoisting | Hoist state to the lowest common ancestor and avoid passing it to composables that don't need it. |
| S4 | https://developer.android.com/develop/ui/compose/resources | Use the stringResource API to retrieve a string statically defined in XML resources. |
| T1 | https://developer.android.com/develop/ui/compose/testing/migrate-v2 | Compose test v2 APIs enforce InputMode.Touch by default at the start of each test |
| T1 | repo:e9f50b0:app/src/test/java/com/example/tv/ui/home/HomeScreenTest.kt | createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard)) |
| T2 | https://developer.android.com/develop/ui/compose/touch-input/focus/testing-focus | Simulate arrow keys or D-pad directional keys using Key.DirectionDown |
| T2 | repo:e9f50b0:app/src/test/java/com/example/tv/ui/home/HomeScreenTest.kt | pressKeys(listOf(Key.DirectionRight, Key.DirectionCenter)) |
| T3 | https://developer.android.com/develop/ui/compose/touch-input/focus/testing-focus | asserting its state using assertIsFocused() and assertIsNotFocused() |
| T3 | https://developer.android.com/develop/ui/compose/state-saving | There are specific APIs to achieve this, such as StateRestorationTester. |
| T3 | Operator decision, 2026-11-27 | A test asserts what a caller or user observes |
| T4 | repo:e9f50b0:app/src/test/resources/robolectric.properties | qualifiers=w960dp-h540dp-land-television-xhdpi |
| T5 | repo:e9f50b0:app/src/test/java/com/example/tv/FakeImageLoaderRule.kt | Answers every image request with a blank image, so tests never reach the network. |
| R1 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/jetpack-compose/jetpack-compose-performance/SKILL.md | Always specify both primitive `key`s (`Int`, `Long`, `String`) **and** `contentType`s for all items in lazy layouts |
| R1 | https://dl.google.com/android/maven2/androidx/compose/foundation/foundation-android/1.13.0/foundation-android-1.13.0-sources.jar!commonMain/androidx/compose/foundation/lazy/layout/LazyLayout.kt | factory.getContentType(slotId) == factory.getContentType(reusableSlotId) |
| R1 | https://dl.google.com/android/maven2/androidx/compose/foundation/foundation-android/1.13.0/foundation-android-1.13.0-sources.jar!commonMain/androidx/compose/foundation/lazy/LazyDsl.kt | Note that null is a valid type and items of such type will be considered compatible. |
| R2 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/jetpack-compose/jetpack-compose-performance/SKILL.md | Use standard `Row` or `Column` with `for` or `forEach` loops for small or bounded collections (e.g. 1 to 10 items) |
| R3 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/jetpack-compose/jetpack-compose-performance/SKILL.md | Collect shared `Flow`s once in the parent container preceding lazy layouts; never call `collectAsStateWithLifecycle()` per visible item. |
| R3 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/jetpack-compose/jetpack-compose-performance/SKILL.md | resolve them once in the parent container or screen and propagate the resolved values down as parameters |
| R4 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/jetpack-compose/jetpack-compose-performance/SKILL.md | Never perform side-effects directly in the Composable body during composition; wrap them in `SideEffect`, `LaunchedEffect`, or user event callbacks. |
| R4 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/jetpack-compose/jetpack-compose-performance/SKILL.md | Never use `LaunchedEffect` for synchronous operations |
| R4 | https://developer.android.com/develop/ui/compose/side-effects | Using a SideEffect guarantees that the effect executes after every successful recomposition. |
| R4 | https://developer.android.com/develop/ui/compose/touch-input/focus/request-focus | To place initial focus on a specific component when a screen first appears, trigger requestFocus() inside a LaunchedEffect(Unit) |
| R5 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/jetpack-compose/jetpack-compose-performance/SKILL.md | Wrap frequently changing state reads in lambdas (such as `Modifier.offset` or `Modifier.graphicsLayer`) so reads occur in Layout or Draw phase rather than Composition. |
| R6 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/jetpack-compose/jetpack-compose-performance/SKILL.md | Always pass all input variables and composable parameters referenced inside `remember` as calculation keys. |
| R7 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/jetpack-compose/jetpack-compose-performance/SKILL.md | never add `@Immutable` or `@Stable` to models containing collections (`List`, `Set`, `Map`) |
| R7 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/jetpack-compose/jetpack-compose-performance/SKILL.md | never recommend replacing `kotlin.collections.List<T>` with `ImmutableList<T>` |
| R7 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/jetpack-compose/jetpack-compose-performance/SKILL.md | already skips composables with unstable parameters (including standard `kotlin.collections.List`) when instance equality (`===`) matches |
| R7 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/jetpack-compose/jetpack-compose-performance/SKILL.md | Annotating models or using `ImmutableList` forces structural equality (`.equals()`) |
| R8 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/jetpack-compose/jetpack-compose-performance/SKILL.md | Avoid `onGloballyPositioned`; use `Modifier.onVisibilityChanged` for viewport tracking, `Modifier.onPlaced` or `Modifier.onLayoutRectChanged` for local bounds |
| R9 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/jetpack-compose/jetpack-compose-performance/SKILL.md | Use Coil's `AsyncImage` for loading images from the internet |
