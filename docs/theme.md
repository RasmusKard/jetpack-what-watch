# Theme reference

What each token of the what.watch theme means, so a component picks the token by its job. The values live in [`ui/theme`](../app/src/main/java/com/rasmuskard/whatwatch/ui/theme), and the [theme specimen](../README.md#debug-specimens) shows them on a TV.

## Line box

- Every line height is a multiple of 4 sp.
- A single line of any style is exactly its line height tall, so a font swap moves no layout vertically. Each style centres its text in the line height and trims nothing, without font padding.
- Compose does not shrink a single line below the font's own line box (its ascent plus descent). A line height must be at least that tall at the style's size, or the line grows past it.
- Every style uses tabular figures, so a changing number does not move the text beside it.
- No text is smaller than 12 sp.

The tests in `AppThemeTest` check each rule and name the styles that break one.

## Text styles

| Style | Use it for |
|---|---|
| `displayLarge` | The rolled title's name when it is short, or one large numeral. |
| `displayMedium` | The rolled title's name at its usual length. |
| `displaySmall` | The rolled title's name when it is long; a screen's main heading. |
| `headlineLarge`, `headlineMedium`, `headlineSmall` | The heading of a screen region, a panel, a group inside a panel. |
| `titleLarge`, `titleMedium`, `titleSmall` | The name of one item: a list row or card, a control's caption, a small caption above a value. `titleLarge` also labels a screen's main action, such as Roll. |
| `bodyLarge` | Long-form reading: the plot. |
| `bodyMedium` | Default text: descriptions, messages. |
| `bodySmall` | Metadata: year, runtime, vote count, attribution. |
| `labelLarge` | Text inside a button. |
| `labelMedium` | Text inside a chip or a filter value. |
| `labelSmall` | A badge. The smallest text in the app. |

## Colour roles

The screen has three surface levels, each lighter than the one below:

| Level | Role |
|---|---|
| The screen | `background` |
| A panel on the screen | `surface` |
| A control or inset on a panel | `surfaceVariant` |

An image that has not loaded shows `surfaceVariant` in its place. The poster wall behind the filters is the exception: its placeholder posters cycle through `surfaceVariant`, `border`, `tertiaryContainer` and `tertiary`, so they read as different posters and stay clean navy and rust tones when dimmed, and the whole wall is drawn at half opacity.

| Role | Use it for |
|---|---|
| `onBackground`, `onSurface` | Main text. |
| `onSurfaceVariant` | Secondary text, on any of the three levels. |
| `primary` | The one accent, which means "the remote is here": every component shows it on the focused control. |
| `secondary` | A selected item that does not have focus. |
| `tertiary` | A rare second accent, such as a badge or a highlight. |
| `tertiaryContainer` | An excluded item that does not have focus, such as a genre left out of the roll. |
| `on*`, `*Container`, `on*Container` | Text on an accent, a container in the accent's family, and text on that container. |
| `inverseSurface`, `inverseOnSurface`, `inversePrimary` | A light surface with dark text. tv-material's components use it for the focused state. |
| `error`, `onError`, `errorContainer`, `onErrorContainer` | Failures. |
| `border`, `borderVariant` | Outlines, strong and subtle. |
| `scrim` | Dimming behind an overlay. |
| `surfaceTint` | Not used by the app. It equals `primary`. |

Body text reaches a contrast of 4.5 to 1 in these pairs, and `AppColorSchemeTest` checks each one:

- every `on*` role on its own base;
- `onSurface` and `onSurfaceVariant` on all three surface levels;
- `primary`, `secondary`, `tertiary` and `error` as text on `background` and `surface`;
- `inverseOnSurface` and `inversePrimary` on `inverseSurface`.

## Spacing steps

| Step | Use it for |
|---|---|
| `xxs` | Between an icon and its label; between two lines that read as one. |
| `xs` | Padding inside a small control; between a caption and its value. |
| `sm` | Padding inside a control; between the items of one tight group. |
| `md` | Between sibling controls. The smallest gap that holds a focused neighbour's scale and border. |
| `lg` | Between groups; the column gutter of the 12-column grid that fills the safe area. |
| `xl` | Between the regions of a screen. |
| `xxl` | Between a heading block and the content below it. |
| `safeAreaHorizontal`, `safeAreaVertical` | The TV overscan margin. `ScreenFrame` applies it; nothing else should. |

## Shapes

| Shape | Use it for |
|---|---|
| A pill | Buttons and other actions, so an action never looks like a chip. tv-material's `Button` is a pill by default. |
| `extraSmall` | Badges and other marks no taller than a line of text. |
| `small` | Chips and filter values. |
| `medium` | Cards and list rows. tv-material's `Surface` uses it by default. |
| `large` | Panels on the screen. |
| `extraLarge` | Dialogs and other overlays. |

A poster has the `medium` corners of a card.
