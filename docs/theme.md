# Theme reference

What each token of the what.watch theme, Reels, means, so a component picks the token by its job. The values live in [`ui/theme`](../app/src/main/java/com/rasmuskard/whatwatch/ui/theme), and the [theme specimen](specimens.md) shows them on a TV.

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
| `displayLarge` | One large numeral. |
| `displayMedium` | The rolled title's name. |
| `displaySmall` | A reel's value; the rolled title's name past 30 characters. |
| `headlineLarge`, `headlineMedium`, `headlineSmall` | The heading of a screen region, a panel, a group inside a panel. |
| `titleLarge`, `titleMedium`, `titleSmall` | The name of one item: a list row or card, a control's caption, a small caption above a value. `titleLarge` also labels a screen's main action, such as Roll. |
| `bodyLarge` | Long-form reading: the plot. |
| `bodyMedium` | Default text: descriptions, messages. |
| `bodySmall` | Metadata: year, runtime, vote count, attribution. |
| `labelLarge` | Text inside a button. |
| `labelMedium` | Text inside a chip or a filter value. |
| `labelSmall` | A badge or a count, such as "+3" on a genre summary. The smallest text in the app. |

Three more styles in `AppTextStyles` cover what has no slot above:

| Style | Use it for |
|---|---|
| `roll` | The Roll window's label. |
| `factValue` | A fact's value, such as a title's rating; a reel's value too long for `displaySmall`. |
| `wordmark` | The what.watch wordmark in the header. |

## Colours

`Palette` holds every colour the app draws. No component uses a hex value of its own.

| Colour | Hex | Job |
|---|---|---|
| Aubergine | `#211628` | The screen. |
| Plum | `#34243F` | A window: a panel, a dialog, a filter that narrows the roll, a title's facts. |
| Linen | `#F6EEE8` | Text, and the fill of the main action. |
| Heather | `#C4B3CA` | Quiet text, and the outline of a filter that narrows the roll and of a button. |
| Dusk | `#8A7894` | The outline of a filter that narrows nothing, other off states, and the rules between a window's parts. Never text: it does not reach 4.5 to 1. |
| Ice | `#93D9F2` | The focus ring, and nothing else. |
| Apricot | `#F3B07C` | The Genres filter colour, through `FilterColors`, which also marks an included genre. |
| Lilac, Gold, Leaf, Rose | `#C9A7F2`, `#F2C14E`, `#8CD67F`, `#F28BA8` | Filter colours only, through `FilterColors`. Rose is also the error colour. |
| Black | `#000000` | The scrim behind a dialog, at 75 %. |
| PlexGold | `#EBAF00` | Plex's brand gold, for the Plex mark only. |

`FilterColors` gives each filter its colour, for its icon and, while the filter narrows the roll, its value, both on its reel and in the dialog that edits it: Type Lilac, Rating Gold, Year Leaf, Votes Rose, Genres Apricot. Colour never carries a filter's state alone: a narrowing filter also has a solid outline.

## Colour roles

tv-material's components read colour roles, and each role is one of the colours above:

| Role | Colour | Use it for |
|---|---|---|
| `background` | Aubergine | The screen. |
| `surface`, `surfaceVariant` | Plum | A window on the screen, and an image that has not loaded. |
| `onBackground`, `onSurface` | Linen | Main text. |
| `onSurfaceVariant` | Heather | Quiet text, on the screen or a window. |
| `primary`, `surfaceTint` | Ice | Focus. Components draw the focus ring from `FocusLook.kt`, not from this role. |
| `primaryContainer`, `onPrimaryContainer` | Linen, Aubergine | The main action's fill and its text. |
| `secondary`, `secondaryContainer`, `onSecondaryContainer` | Heather, Plum, Linen | A chosen item: the window look. |
| `tertiary` | Apricot | Nothing of the app's own: an included genre takes the Genres filter colour. |
| `tertiaryContainer`, `onTertiaryContainer` | Aubergine, Heather | An excluded item. |
| `error`, `errorContainer`, `onErrorContainer` | Rose, Plum, Linen | Failures, and an action that throws choices away. |
| `border` | Heather | An outline. |
| `borderVariant` | Dusk | A quiet outline: a filter that narrows nothing; a rule inside a window. |
| `inverseSurface`, `inverseOnSurface`, `inversePrimary` | Linen, Aubergine, Plum | A light surface with dark text. |
| `scrim` | Black | Dimming behind an overlay. |
| `onPrimary`, `onSecondary`, `onTertiary`, `onError` | Aubergine | Text on the colour they name. |

`AppColorSchemeTest` checks these contrasts:

- every `on*` role on its own base, and every `on*Container` on its container, at 4.5 to 1;
- `onSurface` and `onSurfaceVariant` on the screen and on a window, at 4.5 to 1;
- `primary`, `secondary`, `tertiary` and `error` as text on `background` and `surface`, at 4.5 to 1;
- `inverseOnSurface` and `inversePrimary` on `inverseSurface`, at 4.5 to 1;
- every filter colour on Aubergine and on Plum, at 4.5 to 1;
- the Ice ring and both outlines against Aubergine and Plum, at 3 to 1.

## Focus

One focus look everywhere, from `FocusLook.kt`: the focused element grows to 1.05 and shows a 3 dp Ice ring 4 dp outside its edge. Its fill, text and outline do not change. Pressed, it returns to full size and keeps the ring. Space between focusable elements must hold the ring and the scale: `md` does. A container that clips its content, such as a scrolling list, must leave `focusReach` around each focusable inside it, or `ControlFocusReach` for one-line controls.

## Buttons

`AppButton` has three looks, picked with `ButtonKind`:

| Kind | Look | Use it for |
|---|---|---|
| `Main` | Linen fill, Aubergine text | The screen's main action: Roll, Roll again, Try again, Done. |
| `Outline` | No fill, 2 dp Heather outline, Linen text | Every other action. |
| `Destructive` | No fill, 2 dp Rose outline, Rose text | An action that throws choices away, such as Delete preset. |

A disabled button has a Plum fill at 40 % and Linen text at 50 % over that fill, no outline, and cannot take focus. A saved preset is an `Outline` button, filled Plum while it holds the current filters. Buttons pad their text by `lg` on each side.

`RoundIconButton` is an `Outline` button 48 dp round that shows only its icon, for actions an icon names well: the result screen's trailer, Plex, watchlist and don't-suggest buttons. The line under the buttons names the one that has focus. The Plex mark keeps its PlexGold.

## Reels

`Reel.kt` draws each filter as a window in the filters screen's row. A filter that narrows the roll is a Plum window with a 2 dp Heather outline, its icon and numbers in the filter's colour. A filter that narrows nothing is a 2 dp dashed Dusk outline on no fill. The two Type halves follow the same rule, and an off half slashes its icon. The Roll window is the `Main` button look in `large` corners.

## Dialogs

`AppDialog` draws a Plum window with `extraLarge` corners over a black scrim at 75 %. A filter's wheel dialog draws its title icon and the values on its wheels in the filter's colour, as its reel does.

## Title facts

`FactsBand.kt` draws a title's facts on the result screen as one Plum window with `medium` corners: rating, year, runtime and votes in equal columns split by 1 dp Dusk rules, then a Dusk rule and the genres. Each caption carries its filter's icon in the filter's colour; runtime has no filter, so its clock is Heather. Genre icons are Apricot and their names Linen. The window takes no focus.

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

| Shape | Corner | Use it for |
|---|---|---|
| `extraSmall` | 6 dp | The inner corners of the two Type half-windows; badges. |
| `small` | 12 dp | Chips and filter values. |
| `ButtonShape` | 14 dp | Buttons, so an action never looks like a chip. |
| `medium` | 16 dp | Cards, posters and wheels. tv-material's `Surface` uses it by default. |
| `large` | 18 dp | The reels and the Roll window. |
| `extraLarge` | 24 dp | Dialogs and other overlays. |
