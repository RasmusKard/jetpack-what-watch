> Copied from https://github.com/owl-listener/designer-skills, files `visual-critique/skills/critique-color/SKILL.md` and `visual-critique/commands/critique-screen.md`, commit 9a6930cf84a822eb458624bd11c61aac5bbdf224.
> Licence: MIT. Copyright (c) 2026 MC Dean.
> Changed: copied only the output format sections named below. The text of each section is unchanged.

From `visual-critique/skills/critique-color/SKILL.md`:

## Output Format
For each dimension — Contrast, Palette Coherence, Semantic Use, Accessibility — provide:
1. **Observation** — what you see (neutral, factual)
2. **Problem** — what is broken and why it matters
3. **Fix** — a specific, actionable change (include ratio, token name, or pairing where applicable)
Rate each dimension: `pass` / `minor issue` / `major issue`.

From `visual-critique/commands/critique-screen.md`:

8. **Prioritise** — Collect every flagged issue from all seven critiques and rank them:
   - **P1 — Critical**: Breaks usability, accessibility, or brand compliance; fix before shipping.
   - **P2 — Important**: Degrades experience or creates inconsistency; fix in current sprint.
   - **P3 — Polish**: Minor visual refinement; address when capacity allows.

## Output
A single prioritised fix list grouped by priority level. Each item includes:
- **Issue**: what is wrong
- **Dimension**: which critique area it belongs to (Hierarchy / Brand / Composition / Typography / Colour / Affordance / Density)
- **Fix**: the specific change required
Conclude with a one-paragraph overall assessment noting the strongest and weakest dimension.
