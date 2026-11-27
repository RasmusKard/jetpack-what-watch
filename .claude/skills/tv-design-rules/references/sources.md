# Sources of the tv-design-rules rules

One row per rule and source. The quote is a sentence from the source that states the rule. `Operator decision, <date>` marks a rule the operator decided, with the decision as the quote. Run `python3 -I .claude/skills/tv-design-rules/scripts/check_sources.py` to fetch every source and confirm that each rule has a row and each quote is in its source.

## Where the sources disagree

- Safe area. Google's layouts guide and the Compose for TV layouts guide both state 48 dp at the sides and 27 dp at the top and bottom, and LO2 uses that. The same layouts guide also rounds 27 dp off to 24 dp in its overscan-margin figure, and gives 58 dp by 28 dp in the sentence after it, which matches its 12-column grid. The 2016 guide gave 48 by 27 in pixels of a 1920 by 1080 screen, which is half the dp value. The same guide notes that most modern TVs no longer have overscan issues.
- Text size. No current Google page gives a minimum text size. TY1 takes 12 sp from Google's 2016 TV style guide, archived on the Wayback Machine. The tv-material default type scale goes down to 11 sp.
- Large text. WCAG defines it in points, and its Understanding page for 1.4.3 puts 18 pt and 14 pt at about 24 and 18.5 CSS px. Google's Accessibility Test Framework for Android compares 18 and 14 with the text size in sp, and CO1 follows it, so CO1 and Android's accessibility checks agree.
- Pure white and saturated colour. The current colour guide says only to avoid white backgrounds. The pure-white and saturated-colour advice in CO3 and CO4 comes from the 2016 guide.

| Rule | Source | Quote |
|---|---|---|
| LO1 | https://developer.android.com/design/ui/tv/guides/styles/layouts | Always design at MDPI resolution at 960px * 540px. |
| LO1 | https://developer.android.com/design/ui/tv/guides/styles/layouts | Assets need to aim for 1080p. |
| LO1 | https://developer.android.com/training/tv/playback/compose/layouts | 1080p xhdpi |
| LO1 | https://developer.android.com/training/multiscreen/screendensities | 96x96 (2.0x) for extra-high density (xhdpi) |
| LO2 | https://developer.android.com/design/ui/tv/guides/styles/layouts | position the elements with a 5% margin of 48dp on the left and right sides, and 27dp on the top and bottom of a layout |
| LO2 | https://developer.android.com/training/tv/playback/compose/layouts | Adding a 5% margin of 48 dp on the left and right edges and 27 dp on the top and bottom edges to a layout helps ensure that screen elements in the layout are within the overscan-safe area. |
| LO2 | https://developer.android.com/docs/quality-guidelines/tv-app-quality | The app does not display any text or functionality that is partially cut off by the edges of the screen. |
| LO3 | https://developer.android.com/design/ui/tv/guides/styles/layouts | Don't adjust or clip background screen elements to the overscan safe area. |
| LO4 | https://developer.android.com/design/ui/tv/guides/foundations/design-for-tv | the average distance between a TV and its viewers is 3 meters (10 feet) |
| LO4 | https://developer.android.com/design/ui/tv/guides/foundations/design-for-tv | it is important to make sure that text and other elements are large enough to be seen from a distance or limit the amount of text and reading on TV screens |
| LO4 | https://developer.android.com/training/tv/playback/compose/layouts | Break text into small chunks that users can quickly scan. |
| LO5 | https://developer.android.com/design/ui/tv/guides/styles/layouts | Design each direction (up, down, left, right) to have a clear purpose and navigation pattern |
| LO5 | https://developer.android.com/training/tv/get-started/navigation | Categories can be traversed on the vertical axis, and items within each category can be browsed on the horizontal axis. |
| LO5 | https://developer.android.com/training/tv/get-started/navigation | Avoid complex and nested layout hierarchies. |
| LO6 | https://developer.android.com/design/ui/tv/guides/styles/layouts | it's important to consider the padding between items and the size increase of focused states |
| LO6 | https://developer.android.com/training/tv/get-started/navigation | Make sure to provide sufficient padding within the focusable and selectable controls so that the highlights around them are clearly visible. |
| LO7 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/tv/leanback-to-compose-tv-migration/SKILL.md | You must constrain reading width using `Modifier.widthIn(max = 600.dp)` on text columns for long-form text. |
| FO1 | https://developer.android.com/design/ui/tv/guides/styles/focus-system | At any given time, users should be able to focus on only one focusable element. |
| FO1 | https://developer.android.com/training/tv/get-started/navigation | it is important to always have an item in focus that a user can take action on immediately after your app starts or any time it is idle |
| FO2 | https://developer.android.com/design/ui/tv/guides/styles/focus-system | Focus indicators are a distinct visualization of a focused element. |
| FO2 | https://developer.android.com/training/tv/get-started/navigation | The success of an app's navigation scheme on TV devices depends on whether a user can quickly determine what user interface element is in focus. |
| FO2 | https://developer.android.com/training/tv/get-started/navigation | Use a uniform scheme for indicating focus across your application. |
| FO2 | https://developer.android.com/design/ui/tv/guides/styles/focus-system | Each state of a focusable element is configured by adjusting the following properties |
| FO2 | https://developer.android.com/design/ui/tv/guides/styles/focus-system | Default scaling values are: 1.025, 1.05 and 1.1x. |
| FO3 | https://www.w3.org/TR/WCAG22/ | The visual presentation of the following have a contrast ratio of at least 3:1 against adjacent color(s): User Interface Components Visual information required to identify user interface components and states |
| FO3 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/tv/leanback-to-compose-tv-migration/SKILL.md | To avoid washed out colors on TV displays with low contrast ratios, the design uses high-contrast palettes and distinct visual indicators so focused states remain visible across different TV panels. |
| FO4 | https://developer.android.com/training/tv/get-started/navigation | Ensure that a user with a D-pad controller can navigate to all visible controls on the screen. |
| FO4 | https://developer.android.com/training/tv/get-started/navigation | If there isn't a straight path to get to a control, consider relocating it. |
| FO4 | https://www.w3.org/TR/WCAG22/ | If keyboard focus can be moved to a component of the page using a keyboard interface , then focus can be moved away from that component using only a keyboard interface |
| FO4 | https://github.com/android/skills/blob/7f7b21730a605d112ca9f79b6e40105ce7b670ee/tv/leanback-to-compose-tv-migration/SKILL.md | with components organized into clear spatial grids and carousels without focus traps |
| FO5 | https://developer.android.com/design/ui/tv/guides/styles/focus-system | A focusable element has the 3 main states: default, focused and pressed, with additional states: enabled, disabled and selected forming a matrix. |
| FO5 | https://developer.android.com/design/ui/tv/guides/styles/focus-system | In disabled state, the background color and opacity display a lower prominence to express that the object is not clickable. |
| FO6 | https://github.com/rcosteira79/android-skills/blob/fa39ae26f224fac45b32280f66ac839ae57b4c64/plugins/android-skills/skills/compose/references/focus-navigation.md | Touch targets don't apply** — D-pad jumps don't need 48dp |
| FO6 | https://github.com/rcosteira79/android-skills/blob/fa39ae26f224fac45b32280f66ac839ae57b4c64/plugins/android-skills/skills/compose/references/focus-navigation.md | No hover on TV** — `hover ≠ focus`. |
| FO6 | https://developer.android.com/docs/quality-guidelines/tv-app-quality | The app functionality is navigable using five-way D-pad controls |
| FO6 | https://developer.android.com/docs/quality-guidelines/tv-app-quality | The app supports touch and click to enable compatibility with pointer remotes and touchscreen displays. |
| TY1 | https://web.archive.org/web/20161112181946/https://developer.android.com/design/tv/style.html | The minimum recommended font size for TV is 12sp. |
| TY1 | https://dl.google.com/android/maven2/androidx/tv/tv-material/1.1.0/tv-material-1.1.0-sources.jar!androidx/tv/material3/tokens/TypeScaleTokens.kt | val LabelSmallSize = 11.sp |
| TY1 | https://dl.google.com/android/maven2/androidx/tv/tv-material/1.1.0/tv-material-1.1.0-sources.jar!androidx/tv/material3/tokens/TypographyTokens.kt | fontSize = TypeScaleTokens.LabelSmallSize, |
| TY2 | https://developer.android.com/design/ui/tv/guides/styles/typography | For better readability from a distance, use typefaces with large counters and apt optical sizing. |
| TY2 | https://developer.android.com/design/ui/tv/guides/styles/typography | Pair complimentary fonts; for instance, use sans-serif for body text and labels. |
| TY2 | https://developer.android.com/design/ui/tv/guides/styles/typography | Maximize legibility by avoiding decorative fonts. |
| TY2 | https://web.archive.org/web/20161112181946/https://developer.android.com/design/tv/style.html | These picture settings make thin and light typefaces look jagged and make the text difficult for people to read. Therefore you should avoid thin or light typefaces on TV. |
| TY3 | https://developer.android.com/design/ui/tv/guides/styles/typography | large display styles are reserved for short, important text passages, or numerals. They can be used for the main heading of the screen. |
| TY3 | https://developer.android.com/design/ui/tv/guides/styles/typography | Don't use large display styles for section or cluster headings. |
| TY4 | https://developer.android.com/training/tv/accessibility | Ensure that components still fit on the screen at larger text scales. |
| TY4 | https://developer.android.com/training/tv/accessibility | On Android 12 and higher, users can alter the text scaling from the device settings. |
| CO1 | https://www.w3.org/TR/WCAG22/ | The visual presentation of text and images of text has a contrast ratio of at least 4.5:1, except for the following: Large Text Large-scale text and images of large-scale text have a contrast ratio of at least 3:1 |
| CO1 | https://www.w3.org/TR/WCAG22/ | with at least 18 point or 14 point bold |
| CO1 | https://github.com/google/Accessibility-Test-Framework-for-Android/blob/c65cab02b2a845c29c3da100d6adefd345a144e3/src/main/java/com/google/android/apps/common/testing/accessibility/framework/utils/contrast/ContrastUtils.java | public static final int WCAG_LARGE_TEXT_MIN_SIZE = 18; |
| CO1 | https://github.com/google/Accessibility-Test-Framework-for-Android/blob/c65cab02b2a845c29c3da100d6adefd345a144e3/src/main/java/com/google/android/apps/common/testing/accessibility/framework/utils/contrast/ContrastUtils.java | public static final int WCAG_LARGE_BOLD_TEXT_MIN_SIZE = 14; |
| CO1 | https://github.com/google/Accessibility-Test-Framework-for-Android/blob/c65cab02b2a845c29c3da100d6adefd345a144e3/src/main/java/com/google/android/apps/common/testing/accessibility/framework/checks/TextContrastCheck.java | .getScaledDensity(); float dpSize = textSize / density; |
| CO1 | https://www.w3.org/TR/WCAG22/ | (L1 + 0.05) / (L2 + 0.05), where L1 is the relative luminance of the lighter of the colors, and L2 is the relative luminance of the darker of the colors. |
| CO1 | https://www.w3.org/TR/WCAG22/ | L = 0.2126 * R + 0.7152 * G + 0.0722 * B |
| CO2 | https://developer.android.com/training/tv/playback/compose/layouts | Use light text on a dark background. This style is easier to read on a TV. |
| CO2 | https://developer.android.com/design/ui/tv/guides/styles/color-system | Build from dark themes, to create cinematic experiences. |
| CO3 | https://developer.android.com/design/ui/tv/guides/foundations/color-on-tv | Color choices can affect power consumption on TV. Using darker colors saves power. Avoid using white background unless necessary. |
| CO3 | https://web.archive.org/web/20161112181946/https://developer.android.com/design/tv/style.html | You should avoid pure whites on large areas of the screen. |
| CO4 | https://web.archive.org/web/20161112181946/https://developer.android.com/design/tv/style.html | For highly saturated colors (especially reds, greens and blues) you should review them when used to fill significant areas of the screen. |
| CO4 | https://web.archive.org/web/20161112181946/https://developer.android.com/design/tv/style.html | You should also avoid using very dark or muddy colors, as TV settings may display these colors with exaggerated contrast, causing them to be indistinguishable. |
| CO5 | https://developer.android.com/design/ui/tv/guides/foundations/color-on-tv | Avoid relying solely on color to convey information. |
| CO6 | https://developer.android.com/design/ui/tv/guides/foundations/color-on-tv | Pay attention to common TV problems, like banding, when using gradients. |
| CO6 | https://developer.android.com/design/ui/tv/guides/foundations/color-on-tv | If gradients are not essential for your design, consider using solid colors or subtle patterns instead. |
| CO7 | https://developer.android.com/design/ui/tv/guides/foundations/color-on-tv | When designing basic UI elements, use the standard sRGB color space to maximize consistency across a range of TV models. |
| CO7 | https://developer.android.com/design/ui/tv/guides/foundations/color-on-tv | For the most consistent representation, design and test your colors for Standard picture mode. |
| CO8 | https://developer.android.com/design/ui/tv/guides/styles/color-system | Android TV does not support wallpaper, meaning user generated schemes are not supported |
| DD1 | https://github.com/anthropics/skills/blob/e4bb5d960d87126ff3b3a8af1a104b7db67560ba/skills/frontend-design/SKILL.md | You can come up with one concrete subject, the design's audience, and the design's primary job, as a proposal. |
| DD1 | https://github.com/anthropics/skills/blob/e4bb5d960d87126ff3b3a8af1a104b7db67560ba/skills/frontend-design/SKILL.md | The subject's industry, subject matter, materials, and vernacular are where distinctive visual choices come from |
| DD2 | https://github.com/anthropics/skills/blob/e4bb5d960d87126ff3b3a8af1a104b7db67560ba/skills/frontend-design/SKILL.md | Work in two passes. First, brainstorm a short design plan based on the client's design brief: create a compact token system with color, type, layout, and principles. |
| DD2 | https://github.com/anthropics/skills/blob/e4bb5d960d87126ff3b3a8af1a104b7db67560ba/skills/frontend-design/SKILL.md | Color: describe the core base palette as 4–6 named hex values. |
| DD2 | https://github.com/anthropics/skills/blob/e4bb5d960d87126ff3b3a8af1a104b7db67560ba/skills/frontend-design/SKILL.md | revise that part, say what you changed and why |
| DD3 | https://github.com/anthropics/skills/blob/e4bb5d960d87126ff3b3a8af1a104b7db67560ba/skills/frontend-design/SKILL.md | a near-black background with a single bright acid-green or vermilion accent |
| DD3 | https://github.com/anthropics/skills/blob/e4bb5d960d87126ff3b3a8af1a104b7db67560ba/skills/frontend-design/SKILL.md | a monospace face for small data labels |
| DD4 | https://github.com/anthropics/skills/blob/e4bb5d960d87126ff3b3a8af1a104b7db67560ba/skills/frontend-design/SKILL.md | Spend your boldness in one place. Let one element be the memorable thing, keep everything around it quiet and disciplined |
| DD5 | https://github.com/anthropics/skills/blob/e4bb5d960d87126ff3b3a8af1a104b7db67560ba/skills/frontend-design/SKILL.md | Write from the end user's perspective. |
| DD5 | https://github.com/anthropics/skills/blob/e4bb5d960d87126ff3b3a8af1a104b7db67560ba/skills/frontend-design/SKILL.md | A CTA says exactly what happens when it is used |
| DD5 | https://github.com/anthropics/skills/blob/e4bb5d960d87126ff3b3a8af1a104b7db67560ba/skills/frontend-design/SKILL.md | An action keeps the same name through the whole flow |
| DD5 | https://github.com/anthropics/skills/blob/e4bb5d960d87126ff3b3a8af1a104b7db67560ba/skills/frontend-design/SKILL.md | Explain what went wrong and how to fix it |
| RV1 | Operator decision, 2026-11-27 | Reviews run on the `tv-api36` emulator, and the theme specimen is opened with `adb shell am start`, so it needs no navigation and no component. |
| RV1 | https://developer.android.com/tools/adb | adb exec-out screencap -p > screen.png |
| RV2 | https://developer.android.com/design/ui/tv/guides/styles/layouts | position the elements with a 5% margin of 48dp on the left and right sides, and 27dp on the top and bottom of a layout |
| RV2 | https://developer.android.com/training/tv/playback/compose/layouts | 1080p xhdpi |
| RV2 | https://developer.android.com/training/multiscreen/screendensities | 96x96 (2.0x) for extra-high density (xhdpi) |
| RV3 | https://developer.android.com/design/ui/tv/guides/styles/focus-system | A focusable element has the 3 main states: default, focused and pressed, with additional states: enabled, disabled and selected forming a matrix. |
| RV4 | Operator decision, 2026-11-27 | Report each text and background pair with its contrast ratio. |
| RV4 | https://github.com/owl-listener/designer-skills/blob/9a6930cf84a822eb458624bd11c61aac5bbdf224/visual-critique/skills/critique-color/SKILL.md | Flag every failing pair with its actual measured ratio and the minimum required. |
| RV4 | https://www.w3.org/TR/WCAG22/ | the contrast ratio for text can be evaluated with anti-aliasing turned off |
| RV5 | https://developer.android.com/training/tv/accessibility | adb shell settings put system font_scale 1.2f |
| RV6 | https://github.com/owl-listener/designer-skills/blob/9a6930cf84a822eb458624bd11c61aac5bbdf224/visual-critique/skills/critique-color/SKILL.md | Rate each dimension: `pass` / `minor issue` / `major issue`. |
| RV6 | Operator decision, 2026-11-27 | Write findings in the per-dimension format (observation, problem, fix, rated pass, minor or major). |
| RV7 | Operator decision, 2026-11-27 | Finish on the operator's Nvidia Shield, because an emulator cannot show the panel's colour. |
| RV7 | https://developer.android.com/design/ui/tv/guides/foundations/color-on-tv | The same color may vary between TV models, computer monitors, and mobile devices. |
