---
name: compose-tv
description: Rules for writing and reviewing Jetpack Compose for TV code in this repo. Covers tv-material components, Navigation 3 routes, D-pad focus (initial focus, focus restoration, focus groups, key handling, focus styling through component parameters), the view model, Route and Screen structure, Robolectric screen tests in keyboard input mode, and a review checklist. Load it before you write, change or review a composable, view model, navigation route or UI test in this repo.
---

# Compose for TV

Read this file in full before you write or review UI code. Each rule has an id. `references/sources.md` gives the source of every rule by id, and `references/examples.md` holds a compiled example for the rules named in its headings: open it when you apply a focus, structure or test rule.

Visual decisions belong to the `tv-design-rules` skill: sizes, spacing, the safe area, colour, type, and what focus looks like. This skill says how the code applies them.

## Before you write code

- **P1.** Versions are in `gradle/libs.versions.toml`. Before you use an API that this repo does not use yet, read its API reference for that version, through the context7 tool or developer.android.com. Do not write it from memory.
- **P2.** The checks are listed in `README.md`. detekt runs the Compose rules from `io.nlopez.compose.rules`, and this skill does not repeat them. They check that a composable has a `modifier` parameter after its required parameters, applies it at the root and does not reuse it. They also check parameter order, mutable parameters, `remember` around `mutableStateOf`, lambdas read inside restartable effects, and view model forwarding and injection.

## Libraries

- **L1.** Take components and the theme from `androidx.tv.material3`, never from `androidx.compose.material3`. Each library has its own `MaterialTheme`, so mixing them gives inconsistent colours, type and shapes. The mobile components are not optimized for TV interaction.
- **L2.** Use the foundation lazy layouts `LazyColumn`, `LazyRow` and `LazyVerticalGrid`. The `TvLazy*` layouts from `tv-foundation` are deprecated.
- **L3.** Do not embed Android Views with `AndroidView`. Every screen is Compose.
- **L4.** Navigation 3: every route is a `@Serializable` object or data class in the sealed `Route : NavKey` interface, the back stack comes from `rememberNavBackStack`, and `NavDisplay` lists `rememberSaveableStateHolderNavEntryDecorator()` first, then `rememberViewModelStoreNavEntryDecorator()`. The first decorator keeps each entry's `rememberSaveable` state through navigation and process death.

## Focus and input

- **F1.** Every screen gives initial focus to its primary element. tv-material components do not take focus on their own. Create the requester with `remember { FocusRequester() }`, attach it with `Modifier.focusRequester`, and call `requestFocus()` in a `LaunchedEffect`.
- **F2.** Call `requestFocus()` only from an effect or an event callback, never from the composable body, which runs on every recomposition. Place the effect where the target is composed, so that it runs once the target exists: inside the branch that shows loaded content, not above a `when` that can still be loading.
- **F3.** Restore focus by stable id, not by index. Keep the focused item's id in `rememberSaveable`, attach the `FocusRequester` to that item, and fall back to the first item when the id is gone. With the L4 decorators, this restores focus after back navigation and after process death.
- **F4.** Give each `LazyRow` in a column of rows `Modifier.focusRestorer()`, so that moving back into a row lands on its last focused item. Pass no fallback requester inside lazy containers: an off-screen item's requester is detached, so the request does nothing and focus goes to the item the D-pad search picks, as if no fallback were passed.
- **F5.** A `Row` or `Column` that must remember its focused child needs `Modifier.focusGroup().focusRestorer()`, because plain rows and columns are no focus boundary. To choose which child gets focus when focus enters a group, set `focusProperties { onEnter = { requester.requestFocus() } }` on the group. Lazy layouts are focus groups already.
- **F6.** Leave D-pad routing to the two-dimensional focus search. Override a direction with `focusProperties` only for an edge the search gets wrong, and never point `up` or `down` at an item inside a lazy list: once that item scrolls away, its requester is detached and the D-pad press does nothing.
- **F7.** Handle keys with `onKeyEvent`, or with `onPreviewKeyEvent` when the handler must see the key before the focused child. Match on `event.type` and on Compose `Key` values such as `Key.DirectionCenter`, never on `KeyEvent.KEYCODE_*`. Return `true` only for the events you handle, because `true` stops the event from reaching anything else.
- **F8.** Show focus through the component's own parameters: tv-material `Button`, `Surface` and the cards take `scale`, `border`, `glow` and `colors`, with focused and pressed variants, from their `*Defaults` objects. On `Button` and `Surface`, every parameter except `glow` also has disabled variants. Add `onFocusChanged` and your own state only when no parameter covers the behaviour.
- **F9.** Do not infer focus from selection. Read focus from `onFocusChanged`: `isFocused` for the element itself, `hasFocus` for a container with a focused child.
- **F10.** The remote's back button pops the back stack through `NavDisplay`'s `onBack`. Draw no on-screen back button, and do not gate leaving the app behind a confirmation.

## State and structure

- **S1.** Each view model exposes one `StateFlow` of a sealed UI state type, built with `stateIn(viewModelScope, WhileUiSubscribed, <loading state>)`. The sealed type has one case per state the screen shows.
- **S2.** Each screen file `<Name>Screen.kt` holds two public composables, plus any private ones and an `internal` `@Preview`. `<Name>Route` takes the callbacks, `modifier` and `viewModel: <Name>ViewModel = hiltViewModel()`, collects the state with `collectAsStateWithLifecycle()` and calls `<Name>Screen`. `<Name>Screen` takes the state, the callbacks and `modifier`. No composable below the Route receives the view model.
- **S3.** Composables below the Route are stateless. They take state and event lambdas, and the caller owns the state. Hoist state to the lowest common ancestor of the composables that read it.
- **S4.** User-visible text comes from `res/values/strings.xml` through `stringResource`.

## Tests

- **T1.** Screen tests run on Robolectric with `createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))` from `androidx.compose.ui.test.junit4.v2`. The v2 rule starts every test in touch mode, where TV focus behaviour is not exercised.
- **T2.** Drive the screen the way a remote does: `onRoot().performKeyInput { pressKey(Key.DirectionDown) }`, and `Key.DirectionCenter` to click.
- **T3.** Assert what the user observes: displayed text with `assertIsDisplayed()`, the focused node with `assertIsFocused()`, and the values a callback received. Test focus restoration with `StateRestorationTester.emulateSavedInstanceStateRestore()`.
- **T4.** Robolectric renders at `w960dp-h540dp-land-television-xhdpi`, set once in `app/src/test/resources/robolectric.properties`.
- **T5.** A test that renders images adds `@get:Rule val imageLoaderRule = FakeImageLoaderRule()`. It answers every request with a blank image, so no test reaches the network, and `requestedData` lists the requested URLs.

## Review checklist

Check every rule above, then these, which detekt does not flag:

- **R1.** Every lazy `items` call passes a primitive `key` and a `contentType` naming the item kind. Compose reuses a composition only for an item of the same content type.
- **R2.** A small, bounded collection, up to about 10 items, uses `Row` or `Column` with a loop instead of a lazy layout.
- **R3.** Flows are collected once at the screen, never with `collectAsStateWithLifecycle()` per lazy item. Composition locals are read once in the parent and passed down.
- **R4.** The composable body has no side effects. They belong in an effect or an event callback. `LaunchedEffect` is for suspending work, and synchronous work goes in `SideEffect`. Exception: `requestFocus()` stays in `LaunchedEffect` (F1, F2), because it must run once, not after every composition.
- **R5.** Fast-changing values such as animated alpha, scale or offset are read in lambdas, `Modifier.graphicsLayer { }` or `Modifier.offset { }`, so the read happens in the layout or draw phase.
- **R6.** `remember` takes every input its calculation reads as a key.
- **R7.** Do not add `@Stable`, `@Immutable` or `ImmutableList` to models that hold collections. Under strong skipping, unstable parameters are compared by instance; the annotations switch to `equals()`, which walks the collection whenever the instances differ.
- **R8.** No `onGloballyPositioned`. Use `onPlaced`, `onLayoutRectChanged` or `onVisibilityChanged`.
- **R9.** Remote images load through Coil's `AsyncImage`.
