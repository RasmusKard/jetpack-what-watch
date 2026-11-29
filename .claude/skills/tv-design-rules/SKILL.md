---
name: tv-design-rules
description: Visual rules and sources for this Android TV app's UI: safe area, focus states, text size, contrast, colour, choosing a design direction, and the screenshot review procedure. Load before designing, theming, styling or reviewing any screen, component, colour, font, spacing or focus look.
---

# TV design rules

Read this file in full before you design or review UI. How code applies the rules is in the `compose-tv` skill.

## Layout

- **LO1.** Design at 960 by 540 dp, the 16:9 TV screen at 1 dp per pixel. Make image assets for 1080p, where the screen is 1920 by 1080 px and 1 dp is 2 px.
- **LO2.** Keep all text and controls 48 dp from the left and right edges and 27 dp from the top and bottom. On a 1080p screenshot that is 96 px and 54 px.
- **LO3.** Let backgrounds and decorative images fill the whole screen. Do not clip them to the safe area.
- **LO6.** Leave room for the focused state. The space around an item must hold its focused scale and border without overlapping its neighbours.

## Focus

- **FO2.** Every focusable element shows a focused state built from scale, border, glow or colour, with one focus scheme across the app. Google's default scale steps are 1.025, 1.05 and 1.1.
- **FO3.** The parts of a component that show its state contrast at least 3 to 1 with the colours next to them, by WCAG 2.2 success criterion 1.4.11.
- **FO5.** Design default, focused and pressed states, and disabled and selected where they apply. A disabled element differs in background colour and opacity.
- **FO6.** Design no hover states and no touch-target sizes. The app is driven by a D-pad.
- **FO7.** Every interactive component has a test that states its press budget: the most remote presses a named task may take, such as "votes from 5 000 to 100 000 in at most 12 presses". Write it as a Robolectric screen test by the `compose-tv` skill's rules T1 to T3. The test's name states the task and the budget, it presses no more keys than the budget, and it asserts what the viewer sees at the end.

## Type

- **TY1.** No text smaller than 12 sp. The tv-material default `labelSmall` is 11 sp, so do not use it unchanged.
- **TY2.** Use sans-serif typefaces for body text and labels. Avoid thin or light weights and decorative fonts, because TV sharpening makes thin strokes look jagged.
- **TY3.** Reserve `displayLarge` for short, important text or numerals, such as a screen's main heading. Never use display styles for section or cluster headings.

## Colour

- **CO1.** Body text contrasts at least 4.5 to 1 with its background, and large text at least 3 to 1. Large text is at least 18 sp, or 14 sp bold. Compute the ratio with `scripts/contrast.py`.
- **CO2.** Use a dark colour scheme with light text. Avoid white backgrounds and pure white over large areas.
- **CO4.** Check highly saturated reds, greens and blues on a real TV before they fill large areas. Avoid very dark or muddy colours, which TV picture settings can make indistinguishable.
- **CO5.** Never carry information by colour alone. Pair it with text, an icon or a shape.
- **CO6.** Gradients band on TV panels. Prefer solid colours, and keep any gradient subtle.

## Choosing a design direction

- **DD2.** Before you propose a theme or a component's look, open `references/design-direction.md`. Write a token plan: four to six named colours as hex values, the typefaces and their roles, a layout concept, and the principles that make this design specific. Review the plan against the default looks in that file, revise every part that reads as a default, and say what you changed and why. Build only after that review.
- **DD3.** A near-black background with one bright accent and monospace data labels is one of the default looks. A dark theme must earn its identity in type, colour and layout.

## Review procedure

Follow these steps for every theme, component or screen review.

- **RV1.** Take screenshots on a `tv-api36` emulator borrowed from the device pool by running `python3 -I scripts/device/pool.py run -- python3 -I scripts/review/presses.py` from the repo root, naming the remote presses that reach the states you review. It opens the theme specimen unless `--activity` names another screen, saves a screenshot and the layout tree before the first press and after each one, and names the focused element at each step.
  To review the result screen, start `com.rasmuskard.whatwatch/.MainActivity` and press Roll. The debug build talks to the real API: its first Roll creates a device account, and each Roll records the shown title as watched for that device. Both are fine in reviews and tests.
- **RV2.** Check the safe area on the 1920 by 1080 px screenshot: no text or control within 96 px of the left and right edges or 54 px of the top and bottom.
- **RV3.** Check each focusable component in its unfocused, focused, pressed and disabled states, against FO2, FO3 and FO5.
- **RV4.** List every text and background colour pair the screen uses, with its contrast ratio from `scripts/contrast.py`. Take the colours from the theme's hex values, not from screenshot pixels, which anti-aliasing changes.
- **RV6.** Write the findings per dimension: layout, focus, type, colour and wording. For each, give an observation, the problem and the fix, rated `pass`, `minor issue` or `major issue`. End with one fix list ordered by priority.

## Read before you work on these

| The work | What to read first | The pitfall |
|---|---|---|
| A screen with several rows or panels | https://developer.android.com/design/ui/tv/guides/styles/layouts and https://developer.android.com/training/tv/get-started/navigation | **LO5.** Give each D-pad axis one job, such as rows on the vertical axis and items within a row on the horizontal axis, and avoid nested panels. |
| Long-form text | Skill `leanback-to-compose-tv-migration` | **LO7.** Limit a column of long-form text to 600 dp wide. |
| A screen with real text content | https://developer.android.com/training/tv/accessibility | **TY4.** Layouts must still fit the screen at larger text scales, because on Android 12 and later the viewer can change the text scale in the TV's settings. **RV5.** Check the screen at a larger font scale with `adb shell settings put system font_scale 1.2f`, then set it back to `1.0f`. |
| Interface wording, button labels and error messages | https://github.com/anthropics/skills/blob/e4bb5d960d87126ff3b3a8af1a104b7db67560ba/skills/frontend-design/SKILL.md | **DD5.** Write interface text from the viewer's side, in plain words, so a button names exactly what happens, an action keeps one name through the whole flow, and an error says what went wrong and how to fix it. |
| Reviewing a whole screen or flow | https://www.nngroup.com/articles/ten-usability-heuristics/ | |

## Sources

| Topic | Page |
|---|---|
| TV layouts | https://developer.android.com/design/ui/tv/guides/styles/layouts |
| TV typography | https://developer.android.com/design/ui/tv/guides/styles/typography |
| TV colour | https://developer.android.com/design/ui/tv/guides/styles/color-system and https://developer.android.com/design/ui/tv/guides/foundations/color-on-tv |
| TV focus system | https://developer.android.com/design/ui/tv/guides/styles/focus-system |
| TV navigation | https://developer.android.com/training/tv/get-started/navigation |
| TV app quality checklist | https://developer.android.com/docs/quality-guidelines/tv-app-quality |
| WCAG 2.2 success criterion 1.4.3, contrast of text | https://www.w3.org/TR/WCAG22/ |
| WCAG 2.2 success criterion 1.4.11, contrast of interface components | https://www.w3.org/TR/WCAG22/ |
