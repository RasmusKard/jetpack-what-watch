---
name: tv-design-rules
description: Visual rules for this Android TV app and how to design and review its UI. Covers the overscan safe area, viewing distance, D-pad focus states, minimum text size, text contrast, colour on TV panels, the method for choosing a design direction, and the screenshot review procedure with contrast ratios. Load it before you design, theme, style or review any screen, component, colour, font, spacing or focus look in this repo.
---

# TV design rules

Read this file in full before you design or review UI. Each rule has an id, and `references/sources.md` gives the source of every rule by id. How code applies these rules, such as focus handling and component parameters, is in the `compose-tv` skill.

This skill does not decide the app's visual identity. The operator decides it in the theme step and in each component slice. This skill gives the constraints and the method.

## Layout

- **LO1.** Design at 960 by 540 dp, the 16:9 TV screen at 1 dp per pixel. Make image assets for 1080p, where the screen is 1920 by 1080 px and 1 dp is 2 px.
- **LO2.** Keep all text and controls inside the overscan safe area: 48 dp from the left and right edges, 27 dp from the top and bottom. Text or a control cut off by a screen edge fails Google's TV quality checklist.
- **LO3.** Let backgrounds and decorative images fill the whole screen. Do not clip them to the safe area.
- **LO4.** Design for a viewer about 3 m away. Make text and other elements large enough to read from there, keep screens uncluttered, and break text into short chunks a viewer can scan.
- **LO5.** Give each D-pad axis one job, for example rows on the vertical axis and items within a row on the horizontal axis. Avoid nested panels.
- **LO6.** Leave room for the focused state. The space around an item must hold its focused scale and border without overlapping its neighbours.
- **LO7.** Limit a column of long-form text to 600 dp wide.

## Focus

- **FO1.** Exactly one element has focus at a time. From launch onward, and whenever the app is idle, some element the viewer can act on has focus.
- **FO2.** Every focusable element shows a distinct focused state, so the viewer can tell at a glance what has focus. Build it from scale, border, glow and colour, and use one focus scheme across the app. Google's default scale steps are 1.025, 1.05 and 1.1.
- **FO3.** The parts of a component that show its state contrast at least 3 to 1 with the colours next to them, by WCAG 2.2 success criterion 1.4.11. TV panels with low contrast wash colours out, so the focused state must stay visible on them.
- **FO4.** The viewer can reach every visible control with the D-pad, and focus never gets trapped. Place no control where the D-pad has no straight path to it.
- **FO5.** Design every state a component can be in: default, focused and pressed, and where they apply, disabled and selected. A disabled element shows lower prominence through its background colour and opacity.
- **FO6.** Touch-target sizes and hover states do not apply. The app is driven by a D-pad, and focus replaces hover. Pointer-remote support is a Tier 1 item of Google's checklist that this app does not target.

## Type

- **TY1.** No text smaller than 12 sp (Google's 2016 TV guide; no current page gives a minimum). The tv-material default `labelSmall` is 11 sp, so do not use it unchanged.
- **TY2.** Use legible typefaces with large counters, and sans-serif for body text and labels. Avoid thin or light weights and decorative fonts. TV sharpness settings make thin strokes look jagged.
- **TY3.** Reserve `displayLarge` for short, important text or numerals, such as a screen's main heading. Never use display styles for section or cluster headings.
- **TY4.** Layouts must still fit the screen at larger text scales. On Android 12 and later, the viewer can change the text scale in the TV's settings.

## Colour

- **CO1.** Body text contrasts at least 4.5 to 1 with its background, and large text at least 3 to 1, by WCAG 2.2 success criterion 1.4.3. Large text is at least 18 sp, or 14 sp bold: Google's Accessibility Test Framework for Android reads WCAG's 18 pt and 14 pt as sp. Compute the ratio with `scripts/contrast.py`, which uses the WCAG formula.
- **CO2.** Use light text on a dark background, and build the theme from a dark scheme.
- **CO3.** Avoid white backgrounds and pure white over large areas. Darker colours also use less power on a TV. The pure-white advice is from Google's 2016 TV guide, which the current guide does not repeat.
- **CO4.** Check highly saturated colours, especially reds, greens and blues, on a real TV before they fill large areas. Avoid very dark or muddy colours, which TV picture settings can make indistinguishable. Both points are from Google's 2016 TV guide, and the current guide has no such advice.
- **CO5.** Never carry information by colour alone. Pair it with text, an icon or a shape.
- **CO6.** Gradients band on TV panels. Prefer solid colours, and keep any gradient subtle.
- **CO7.** Choose colours in sRGB and judge them in the TV's Standard picture mode, the default on most TVs.
- **CO8.** Dynamic colour does not apply. Android TV has no wallpaper, so it offers no user-generated colour schemes.

## Choosing a design direction

Open `references/design-direction.md` before you propose a theme or a component's look. It holds the method these rules come from, with the list of default looks.

- **DD1.** Ground the design in the subject. Name the product, its audience and its primary job, and take visual choices from the subject's world.
- **DD2.** Work in two passes. First write a token plan: four to six named colours as hex values, the typefaces and their roles, a layout concept, and the principles that make this design specific. Then review the plan against the default looks in `references/design-direction.md`, revise every part that reads as a default, and say what you changed and why. Build only after that review.
- **DD3.** A near-black background with a single bright accent and monospace data labels is one of the default looks. CO2 asks for a dark theme, so a dark direction must earn its identity in type, colour and layout.
- **DD4.** Spend boldness in one place. One element is memorable, and everything around it stays quiet.
- **DD5.** Write interface text from the viewer's side, in plain words. A button names exactly what happens, an action keeps one name through the whole flow, and an error says what went wrong and how to fix it.

## Review procedure

Follow these steps for every theme, component or screen review.

- **RV1.** Open the screen under review on the `tv-api36` emulator. For a theme or component review, open the theme specimen once it exists, with `adb shell am start -n <applicationId>/<specimen activity>`. Take a screenshot with `adb exec-out screencap -p > screen.png`.
- **RV2.** Check the safe area on the 1920 by 1080 px screenshot: no text or control within 96 px of the left and right edges or 54 px of the top and bottom.
- **RV3.** Check each focusable component in its unfocused, focused, pressed and disabled states, against FO2, FO3 and FO5.
- **RV4.** List every text and background colour pair the screen uses, with its contrast ratio from `scripts/contrast.py`. Take the colours from the theme's hex values, not from screenshot pixels, which anti-aliasing changes.
- **RV5.** Check the screen at a larger font scale: `adb shell settings put system font_scale 1.2f`, then set it back to `1.0f`.
- **RV6.** Write the findings in the format in `references/critique-format.md`: for each dimension an observation, the problem and the fix, rated `pass`, `minor issue` or `major issue`, then one fix list ordered by priority. The dimensions are layout, focus, type, colour and wording. Use the format in `critique-format.md`, not its dimension names. For a whole screen or flow, also apply `references/critique-rubric.md`.
- **RV7.** Finish on the operator's Nvidia Shield. An emulator cannot show how colours look on a real panel, and the same colour differs between TV models.

## Reference files

- `references/design-direction.md`: the design-direction method, copied from Anthropic's `frontend-design` skill without its web passages.
- `references/critique-rubric.md`: cognitive load, Nielsen's heuristics and personas, copied from Impeccable without its phone, web and desktop-keyboard parts.
- `references/critique-format.md`: the per-dimension critique format, copied from designer-skills.
- `references/ten-foot-ui.md`: Google's summary of the 10-foot UI.
- `references/tv-focus-gotchas.md`: TV focus notes from android-skills.
- `LICENSES.md` lists the licence of each copied file.
