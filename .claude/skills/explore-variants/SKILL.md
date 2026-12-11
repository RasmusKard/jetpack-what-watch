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

- Work on a branch named `explore-<part>`, such as `explore-result-buttons`. The exploration is never merged.
- Write each variant as a composable in `app/src/test/java/com/rasmuskard/whatwatch/ui/explore/<Part>Variants.kt`, built from the real components (`AppButton`, `Reel`, …) where they fit. Test sources never ship.
- Render each variant in context: inside the real screen when the part lives in one. When the screen has no slot for the part, add the smallest seam to it, a slot parameter whose default is today's content, and name that seam in the report: it is the only change outside the test sources.
- Sample content comes from the test fixtures, such as `fakeTitle` in `data/`; images load through `FakeImageLoaderRule`.

## 3. Render

Write `<Part>ExploreTest.kt` beside the variants: a class extending `ExploreHarness`, with one test per variant that calls `explore`. The harness (`ExploreHarness`, `explore`, `Variant`, `exploredPart`, `localized`) is in `ui/Explore.kt` in the unit test sources, package `com.rasmuskard.whatwatch.ui`; its doc comments give the details. In the example, `ExplorePage` and `IconDots` stand for the exploration's own composables: the screen around the part, and one variant.

```kotlin
class ResultButtonsExploreTest : ExploreHarness() {
  @Test
  fun `A icon dots`() =
      composeTestRule.explore(
          Variant("result-buttons-a", "A. Icon dots", "Roll keeps its label; the rest are round icons."),
          // The walk ends on the last control; step back to the watchlist toggle and turn it on.
          extra = { press(Key.DirectionLeft); press(Key.DirectionCenter); shot("Watchlist added") },
      ) {
        ExplorePage { IconDots() } // IconDots marks its row with Modifier.exploredPart()
      }
}
```

- `explore` renders the content in English, then in Estonian. In each language it shoots the start, presses Right and shoots each control as it takes focus, then runs `extra` for the states a walk does not reach, such as a toggle turned on.
- Mark the part with `Modifier.exploredPart()`. Every shot is checked before it is kept: no text in the part is cut short, a focused control in it shows its whole focus ring, and its controls sit in the safe area, the focused one with its ring and focus scale. A failed check is a bug in the variant: fix it and render again. Text cut short on purpose, such as a plot that keeps the lines that fit, carries `Modifier.cutByDesign()` from the main sources. A focusable that covers its whole window is the window's surface, so it gets neither the ring check nor the safe-area check.
- Variants keep their state in composition and take their text from `stringResource`. Text that is not in `strings.xml` yet comes from `localized(en, et)`.

Render with `npm run -s explore -- <Part>ExploreTest "<title>"`. It clears `app/build/outputs/explore/`, runs the tests and builds `index.html` there: every variant's sheet on one page, embedded so the file can be sent on its own. It prints the page's path, then the path of each row that changed since the last run that passed, then how many rows did not; or one line per failing test, ending with the path of the PNG of the frame that failed its check. A row, `<variant>/<nn>-<state>.png`, is one state of the part alone at full size, English left and Estonian right. Read every row it prints before showing the variants, and none it leaves out: their bytes match what you read before. The sheets with the whole screen are for the reviewer.

## 4. Review and hand over

- Review each variant by the `tv-design-rules` review steps RV3, RV4 and RV6: states, colour pairs with their ratios from that skill's `scripts/contrast.ts`, and findings per dimension.
- Hand over the `index.html` path, one line per variant on what it tries, the review, and a recommendation with its reason.
- Do not commit the exploration, and do not change shipped code, until the user picks. Then, on a new branch from `main`: implement the chosen variant in the real component, with its press-budget and screen tests and a screenshot test, and delete the exploration. `saveScreenshot` runs the same checks on the whole top window, so the port keeps them.

## Limits

Robolectric draws with the host's graphics, so font hinting and anti-aliasing differ slightly from a TV, and a WebView (the trailer player) draws nothing. Before shipping the chosen variant, check it once on the emulator by the `tv-design-rules` skill's RV1.
