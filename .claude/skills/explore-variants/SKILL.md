---
name: explore-variants
description: Explore several distinct looks for a component or screen region in Compose and compare them as contact sheets of real renders, without changing the shipped UI. Run as /explore-variants <the part to explore>.
disable-model-invocation: true
---

# Explore variants

Build a few looks for one part of the UI, render each in its states on Robolectric, and hand the user one contact sheet per look to pick from. Nothing ships until the user picks. Read the `tv-design-rules` and `compose-tv` skills first: every variant follows them.

## 1. Plan

- Name the part being explored and the states that matter for it beyond what the harness walks (rest, each control focused, both languages): pressed, disabled, selected or long text, where they apply.
- Pick three or four variants that differ on a real axis, such as shape and weight, fill versus outline, icon use, layout or placement. Four tints of one shape are one variant. Default to four when the user names no number.
- For each variant, write the token plan the `tv-design-rules` skill asks for (DD2) and check it against `references/design-direction.md` there. Only colours in `Palette` and the styles in `ui/theme`; a variant that needs a new token says so, and why.
- Every variant keeps the one focus look from `FocusLook.kt`, the safe area, 3:1 on every part that shows state, and the strings in `strings.xml`.

Show the plan and go on unless the user asked to review it first.

## 2. Build, test-only

- Work on a branch named `explore-<part>` from `main`, such as `explore-result-buttons`, and commit the exploration there as you go. The branch is its home and is never merged, so `npm run screenshots` and branch switches need no stash. It renders with the harness its branch has: merge `main` in to pick up harness changes.
- Write each variant as a composable in `app/src/test/java/com/rasmuskard/whatwatch/ui/explore/<Part>Variants.kt`, built from the real components (`AppButton`, `Reel`, …) where they fit. Test sources never ship.
- Render each variant in context, inside the real screen through a host in `ui/ExploreHosts.kt`: `TitlePageHost` puts the part in place of the result page's buttons, `SettingsHost` in place of the settings list, beside the real rail and details. Never copy a screen into the test sources: a copy stops compiling, or drifts from the screen it shows, as soon as `main` changes.
- When no host reaches the part, add a layer to the screen on `main` first, in its own PR: a frame the real screen itself is built from, as `TitlePage` and `SettingsLayout` are, never a test-only parameter. Then add its host beside the others.
- Sample content and callbacks come from `Samples.kt`: `sampleTitles` and `sampleLists`, whose titles fill every field, and `noTitleActions`, `noResultActions` and `noPanelActions`. An empty field hides what it does to the layout. The harness loads posters through `FakeImageLoaderRule`.

## 3. Render

Write `<Part>ExploreTest.kt` beside the variants: a class extending `ExploreHarness`, with one `ExplorePage` and one test that renders every variant on it. The harness (`ExploreHarness`, `ExplorePage`, `Variant`, `ExploreSteps`, `exploredPart`, `exploreTarget`, `localized`) is in `ui/Explore.kt` in the unit test sources, package `com.rasmuskard.whatwatch.ui`, so the exploration in `ui.explore` imports each name it uses from there; its doc comments give the details. In the example, `IconDots` and `TextRow` stand for the exploration's own variants, each taking the title it shows.

```kotlin
package com.rasmuskard.whatwatch.ui.explore

import androidx.compose.ui.input.key.Key
import com.rasmuskard.whatwatch.sampleTitles
import com.rasmuskard.whatwatch.ui.ExploreHarness
import com.rasmuskard.whatwatch.ui.ExplorePage
import com.rasmuskard.whatwatch.ui.TitlePageHost
import com.rasmuskard.whatwatch.ui.Variant
import org.junit.Test

class ResultButtonsExploreTest : ExploreHarness() {
  private val page =
      ExplorePage(
          title = "Result buttons",
          states = sampleTitles.associateBy { it.name },
          walk = {
            walkRight()
            focusOn("watchlist") // IconDots and TextRow mark that button with Modifier.exploreTarget("watchlist")
            press(Key.DirectionCenter)
            shot("Watchlist toggled")
          },
      )

  @Test
  fun variants() =
      page.render(
          Variant("A. Icon dots", "Roll keeps its label; the rest are round icons.") { title ->
            TitlePageHost(title) { IconDots(title) }
          },
          Variant("B. Text row", "Every button keeps its label, in one row.") { title ->
            TitlePageHost(title) { TextRow(title) }
          },
      )
}
```

- `render` renders each variant once per state and per language, English then Estonian, each in a fresh composition inside `host`, and runs `walk` each time, given that state. `walk` defaults to `walkRight()`: shoot the start, press Right and shoot each control as it takes focus. `walkDown()` does the same down a column. A walk that needs a control the start does not reach uses `focusOn("<id>")`, which presses D-pad keys until the control marked `Modifier.exploreTarget("<id>")` has focus, wherever each language starts. A walk that only fits some states reads the state it is given.
- Both languages must take the same shots with the same control focused in each, or the run fails naming the shots that differ. With more than one state, each shot's label starts with its state.
- A variant's outputs are named after it: `A. Icon dots` writes `a-icon-dots.png`, `a-icon-dots/` and `a-icon-dots.json`.
- Mark the part with `Modifier.exploredPart()`, on one node. Every shot is checked before it is kept: no text in the part is cut short, a focused control in it shows its whole focus ring, and its controls sit in the safe area, the focused one with its ring and focus scale. A failed check is a bug in the variant: fix it and render again. A variant stops at its first failed shot, so a run shows one bug per variant. A focus ring past the safe area needs `focusReach(<the control's width or height>)` (`FocusLook.kt`) of room between the control and the safe-area edge, as `SettingsScreen`'s rail has. Text cut short on purpose, such as a plot that keeps the lines that fit, carries `Modifier.cutByDesign()` from the main sources. A focusable that covers its whole window is the window's surface, so it gets neither the ring check nor the safe-area check.
- Variants keep their state in composition and take their text from `stringResource`. Text that is not in `strings.xml` yet comes from `localized(en, et)`.

To see small parts alone, such as icons, tabs or chips, without the screen around them, add a test that calls `exploreComponents(title, states, variants)` with the page's title: one run builds one page. It renders each variant alone, centred, in each state, at rest and then focused, and runs the same checks. It marks the part itself, so these variants carry no `exploredPart`. Its sheet is a grid with a row per state, cropped to the part; the Estonian cells are left out of a variant that looks the same in both languages. Use real drawables and components, never a redrawn copy. The states can be the drawables themselves:

```kotlin
// in ResultButtonsExploreTest, which also imports com.rasmuskard.whatwatch.R and
// com.rasmuskard.whatwatch.ui.component.RoundIconButton
@Test
fun icons() =
    exploreComponents(
        "Result buttons",
        mapOf("Add" to R.drawable.ic_bookmark_add, "Added" to R.drawable.ic_bookmark_added),
        Variant("Round button", "As on the result page.") { icon -> RoundIconButton(icon, "Watchlist", {}) },
    )
```

Render with `npm run -s explore -- <Part>ExploreTest`. It clears `app/build/outputs/explore/`, runs the tests and builds `index.html` there: every variant's sheet on one page, embedded so the file can be sent on its own. It prints the page's path, then the path of each row that changed since the last run that passed, then how many rows did not. When the run fails, it prints one line per failure instead: the test, the variant and what went wrong, ending with the path of the PNG of the frame when a shot failed its check. A row, `<variant>/<nn>-<shot>.png`, is one shot of the part and a 16 dp margin at full size, English left and Estonian right; from `exploreComponents`, one state at rest and focused, then in Estonian when the variant differs there. Read every row it prints before showing the variants, and none it leaves out: their bytes match what you read before. The sheets with the whole screen are for the reviewer.

## 4. Review and hand over

- Review each variant by the `tv-design-rules` review steps RV3, RV4 and RV6: states, colour pairs with their ratios from that skill's `scripts/contrast.ts`, and findings per dimension.
- Hand over the `index.html` path, one line per variant on what it tries, the review, and a recommendation with its reason.
- Do not change shipped code until the user picks. Then port on a new branch from `main`, which has none of the exploration, so the port deletes nothing: implement the chosen variant in the real component, with its press-budget and screen tests and a screenshot test, taking its code from the `explore-<part>` branch. `saveScreenshot` runs the same checks on the whole top window, so the port keeps them. The exploration stays on its branch.

## Limits

Robolectric draws with the host's graphics, so font hinting and anti-aliasing differ slightly from a TV, and a WebView (the trailer player) draws nothing. Before shipping the chosen variant, check it once on the emulator by the `tv-design-rules` skill's RV1.
