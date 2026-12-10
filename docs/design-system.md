# Refresh the Claude Design system

How to bring the what.watch Design System artifact on claude.ai up to date with the code before exploring designs in Claude Design. The code is the source of truth: refresh the design system before an exploration, not after every change.

## Export the theme and icons

```bash
node scripts/design/export.ts <out folder>
```

It writes `tokens.json`, the font, and every icon as SVG from the code at `HEAD`, each token's usage taken from the [theme reference](theme.md). It fails, naming the token, when the theme reference gives a token no job: add the token to the reference first.

## Publish

Ask Claude Code to publish the export to the design system: replace `project/tokens.json`, upload the icons into the Icons and Logo asset groups, and update any README text or component card that names a changed value. The component cards are HTML renditions written by hand, so a change to a component's look means updating its card in the same publish.

## Compare a design with the app

```bash
node scripts/design/render-board.ts <Board.dc.html> [out.png]
```

It renders one board of a design canvas to a 960 × 540 PNG, the size of the app's screen at 1 dp per pixel, so a PR that implements the board can show it beside a screenshot of the app. It needs Google Chrome.
