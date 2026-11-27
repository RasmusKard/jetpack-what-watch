> Copied from https://github.com/rcosteira79/android-skills, file `plugins/android-skills/skills/compose/references/focus-navigation.md`, commit fa39ae26f224fac45b32280f66ac839ae57b4c64.
> Licence: MIT. Copyright (c) 2026 Ricardo Costeira.
> Changed: copied only the section below, unchanged.

## TV and androidx.tv.material3

For Android TV, prefer the TV-tuned components in `androidx.tv:tv-material` (package `androidx.tv.material3`) over regular Material 3 — they ship focus-aware visuals (rings, scale, elevation) and integrate with the leanback navigation model. For lists, use **Compose Foundation's `LazyColumn`/`LazyRow`**, which support D-pad focus on TV — do **not** use `androidx.tv:tv-foundation`'s `TvLazyColumn`/`TvLazyRow`/`TvLazyListState`: those lazy-list APIs are deprecated and have been removed from `androidx.tv.foundation` upstream. Gotchas:

- **Touch targets don't apply** — D-pad jumps don't need 48dp; visual focus indication (ring/scale/glow) matters more.
- **No hover on TV** — `hover ≠ focus`.
- **`Modifier.clickable` registers for D-pad center** automatically; no custom activation handler needed.
- **Don't trap horizontal focus on rows** — a row that swallows `left`/`right` at its edges feels broken. Let edges escape to siblings.
