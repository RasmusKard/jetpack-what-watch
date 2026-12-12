---
name: compose-tv
description: Rules and sources for Jetpack Compose for TV code in this repo: tv-material, D-pad focus, view model and Route/Screen structure, Robolectric screen tests. Load before writing or reviewing composables, view models or UI tests.
---

# Compose for TV

Read this file in full. `references/examples.md` has a compiled example for the rules named in its headings, and visual decisions belong to the `tv-design-rules` skill.

## Before you write code

- **P1.** Before using an API this repo does not use yet, read its reference for the version in `gradle/libs.versions.toml`, through the context7 tool or developer.android.com. Do not write it from memory.

## Libraries

- **L1.** Import components and `MaterialTheme` from `androidx.tv.material3`, never from `androidx.compose.material3`.

## Focus and input

- **F1.** Give each screen initial focus. tv-material components do not take focus on their own. Create the requester with `remember { FocusRequester() }`, attach it with `Modifier.focusRequester`, and call `requestFocus()` in a `LaunchedEffect` placed in the branch where the target is composed, not above a `when` that can still be loading. Never call it from the composable body.
- **F8.** Show focus through the component's own parameters: tv-material `Button`, `Surface` and the cards take `scale`, `border`, `glow` and `colors`, with focused and pressed variants, from their `*Defaults` objects. Use `onFocusChanged` and your own state only when no parameter covers the behaviour.

## State and structure

- **S1.** Each view model exposes one `StateFlow` of a sealed or data UI state type. State that user actions or one-off calls change lives in a private `MutableStateFlow`, exposed with `asStateFlow()`. State built from other flows comes from `combine` and `stateIn(viewModelScope, WhileUiSubscribed, <loading state>)`. A sealed type has one case per state the screen shows.
- **S2.** `<Name>Screen.kt` holds `<Name>Route` and `<Name>Screen`. `<Name>Route` takes the callbacks, `modifier` and `viewModel: <Name>ViewModel = hiltViewModel()`, collects the state with `collectAsStateWithLifecycle()` and calls `<Name>Screen`. `<Name>Screen` takes the state, the callbacks and `modifier`. Only the Route sees the view model. The file may also hold private composables and an `internal` `@Preview`.
- **S4.** User-visible text comes from `res/values/strings.xml` through `stringResource`.

## Tests

- **T1.** Screen tests run on Robolectric with `createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))` from `androidx.compose.ui.test.junit4.v2`. The v2 rule starts every test in touch mode, where TV focus behaviour is not exercised.
- **T2.** Drive the screen the way a remote does: `onRoot().performKeyInput { pressKey(Key.DirectionDown) }`, and `Key.DirectionCenter` to click.
- **T3.** Assert what the user observes: displayed text with `assertIsDisplayed()`, the focused node with `assertIsFocused()`, and the values a callback received.

## Performance

- **R7.** Do not add `@Stable`, `@Immutable` or `ImmutableList` to models that hold collections. Under strong skipping, unstable parameters are compared by instance.

## Read before you work on these

| The work | What to read first | The pitfall |
|---|---|---|
| A list, grid or row of rows | Skills `leanback-to-compose-tv-migration` and `jetpack-compose-performance`, and https://developer.android.com/develop/ui/compose/state-saving | **L2.** The `TvLazy*` layouts from `tv-foundation` are deprecated, so use `LazyColumn`, `LazyRow` and `LazyVerticalGrid`. **F3.** Restore focus by stable id, not by index, with the id in `rememberSaveable` and the first item as the fallback when the id is gone. **F4.** Give each `LazyRow` in a column of rows `Modifier.focusRestorer()` with no fallback requester, because an off-screen item's requester is detached and the request does nothing. **R1.** Every lazy `items` call passes a primitive `key` and a `contentType` naming the item kind. **R3.** Flows are collected once at the screen, never with `collectAsStateWithLifecycle()` per lazy item. |
| A row or column that must remember its focused child | https://developer.android.com/develop/ui/compose/touch-input/focus/focus-restoration and https://developer.android.com/develop/ui/compose/touch-input/focus/focus-group | **F5.** A `Row` or `Column` that must remember its focused child needs `Modifier.focusGroup().focusRestorer()`, because plain rows and columns are no focus boundary. |
| Overriding D-pad directions | Skill `leanback-to-compose-tv-migration` | **F6.** Override a direction with `focusProperties` only for an edge the focus search gets wrong, and never point `up` or `down` at an item inside a lazy list, because once it scrolls away its requester is detached. |
| Handling remote keys | https://developer.android.com/develop/ui/compose/touch-input/keyboard-input/commands | **F7.** Match on `event.type` and on Compose `Key` values such as `Key.DirectionCenter`, never on `KeyEvent.KEYCODE_*`, and return `true` only for the events you handle. |
| Selectable items such as chips | https://developer.android.com/develop/ui/compose/touch-input/focus/react-to-focus | **F9.** Do not infer focus from selection, and read it from `onFocusChanged` with `isFocused` for the element and `hasFocus` for a container with a focused child. |
| A second screen or route | https://developer.android.com/guide/navigation/navigation-3/save-state, https://developer.android.com/guide/navigation/navigation-3/naventrydecorators and https://developer.android.com/training/tv/get-started/navigation | **L4.** Every route is a `@Serializable` object or data class in the sealed `Route : NavKey` interface, the back stack comes from `rememberNavBackStack`, and `NavDisplay` lists `rememberSaveableStateHolderNavEntryDecorator()` first, then `rememberViewModelStoreNavEntryDecorator()`. **F10.** The remote's back button pops the back stack through `NavDisplay`'s `onBack`, so draw no on-screen back button and do not gate leaving the app behind a confirmation. |
| Loading images | Skill `jetpack-compose-performance` and `FakeImageLoaderRule.kt` in the unit test sources | **R9.** Remote images load through Coil's `AsyncImage`. **T5.** A test that renders images adds `@get:Rule val imageLoaderRule = FakeImageLoaderRule()`, which answers every request with a blank image, so no test reaches the network. |
| Animation | Skill `jetpack-compose-performance` | **R5.** Fast-changing values such as animated alpha, scale or offset are read in lambdas, `Modifier.graphicsLayer { }` or `Modifier.offset { }`, so the read happens in the layout or draw phase. |
| Focus on off-screen list items | `androidx/compose/ui/focus/FocusRequester.kt` and `FocusRestorer.kt` in https://dl.google.com/android/maven2/androidx/compose/ui/ui-android/1.13.0/ui-android-1.13.0-sources.jar | Google's `leanback-to-compose-tv-migration` skill says a detached `FocusRequester` throws and that `focusRestorer` needs an opt-in annotation. Neither is true in Compose UI 1.13.0: the request does nothing, and no opt-in is needed. |
