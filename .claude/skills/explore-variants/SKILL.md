---
name: explore-variants
description: Explore several distinct looks for a component or screen region in Compose and compare them as contact sheets of real renders, without changing the shipped UI. Run as /explore-variants <the part to explore>.
disable-model-invocation: true
---

# Explore variants

Build a few looks for one part of the UI, render each in its states on Robolectric, and hand the user one contact sheet per look to pick from. Nothing ships until the user picks. Read the `tv-design-rules` and `compose-tv` skills first: every variant follows them.

## 1. Plan

- Name the part being explored and the states that matter for it: rest, each control focused, pressed, disabled, selected, with long text, in Estonian. Pressed, disabled and Estonian only where they apply.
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

Write `<Part>ExploreTest.kt` beside the variants: one test per variant, set up as the `compose-tv` skill's screen tests (T1, T2), that steps through the states and collects each frame.

```kotlin
// ResultScreen with a `buttons` slot added as the seam above
@Test
fun `variant A`() {
  composeTestRule.setContent { AppTheme { ResultScreen(state, actions, buttons = { VariantA(it) }) } }
  val sheet = ContactSheet()
  sheet.add("Roll again focused", composeTestRule.screenPixels())
  composeTestRule.pressRemote(Key.DirectionRight)
  sheet.add("Watch trailer focused", composeTestRule.screenPixels())
  sheet.writeTo(File("build/outputs/explore/result-buttons-a.png"))
}
```

`ContactSheet` and `screenPixels()` are in the unit test sources under `ui/`. Run the tests with `./gradlew :app:testDebugUnitTest --tests '*ExploreTest'`; the sheets land in `app/build/outputs/explore/`. Read every sheet before showing it: a missing focus ring or clipped text is a bug in the variant, not a finding.

Then write `app/build/outputs/explore/variants.json`, naming each sheet with its variant's name and one line on what it tries, and run `node .claude/skills/explore-variants/scripts/gallery.ts app/build/outputs/explore`. It writes `index.html` there: every sheet on one page, embedded so the file can be sent on its own. Its usage text gives the JSON's shape.

## 4. Review and hand over

- Review each variant by the `tv-design-rules` review steps RV3, RV4 and RV6: states, colour pairs with their ratios from that skill's `scripts/contrast.ts`, and findings per dimension.
- Hand over the `index.html` path, one line per variant on what it tries, the review, and a recommendation with its reason.
- Do not commit the exploration, and do not change shipped code, until the user picks. Then, on a new branch from `main`: implement the chosen variant in the real component, with its press-budget and screen tests, and delete the exploration.

## Limits

Robolectric draws with the host's graphics, so font hinting and anti-aliasing differ slightly from a TV, and a WebView (the trailer player) draws nothing. Before shipping the chosen variant, check it once on the emulator by the `tv-design-rules` skill's RV1.
