import assert from 'node:assert/strict';
import { test } from 'node:test';
import { themeJobs, tokensJson, vectorToSvg } from './export.ts';

const theme = `
| Colour | Hex | Job |
|---|---|---|
| Aubergine | \`#211628\` | The screen. |
| Ice | \`#93D9F2\` | The focus ring. |

\`FilterColors\` gives each filter its colour, for its icon.

| Role | Colour | Use it for |
|---|---|---|
| \`background\` | Aubergine | The screen. |
| \`primary\`, \`surfaceTint\` | Ice | Focus. |

| Style | Use it for |
|---|---|
| \`titleLarge\` | One item's name. |
| \`wordmark\` | The wordmark. |

| Step | Use it for |
|---|---|
| \`md\` | Between siblings. |

| Shape | Corner | Use it for |
|---|---|---|
| \`small\` | 12 dp | Chips. |
| \`ButtonShape\` | 14 dp | Buttons. |

One focus look everywhere, from \`FocusLook.kt\`.
`;

const sources = {
  color: `object Palette {
  val Aubergine = Color(color = 0xFF211628)
  val Ice = Color(color = 0xFF93D9F2)
}

object FilterColors {
  val Rating = Palette.Ice
}

internal val AppColorScheme: ColorScheme =
    with(Palette) {
      darkColorScheme(
          primary = Ice,
          background = Aubergine,
          surfaceTint = Ice,
      )
    }
`,
  type: `
        titleLarge = style(AtkinsonHyperlegibleNext, FontWeight.Bold, 20.sp, 28.sp),
  val wordmark =
      style(AtkinsonHyperlegibleNext, FontWeight.ExtraBold, 24.sp, 32.sp)
          .copy(letterSpacing = (-0.01).em)
`,
  spacing: 'val md = 16.dp',
  shape: `small = RoundedCornerShape(12.dp),
val ButtonShape = RoundedCornerShape(14.dp)`,
  focus: `internal const val FOCUSED_SCALE = 1.05f
internal val FocusRingWidth = 3.dp
internal val FocusRingGap = 4.dp
internal val OutlineWidth = 2.dp`,
  button: `private const val DISABLED_CONTAINER_ALPHA = 0.4f
private const val DISABLED_CONTENT_ALPHA = 0.5f`,
  dialog: 'private const val SCRIM_ALPHA = 0.75f',
};

await test('tokensJson', async (t) => {
  const tokens = tokensJson(sources, themeJobs(theme), 'abc123');

  await t.test('lists the palette, filter colours as aliases, and roles as aliases', () => {
    assert.deepEqual(
      tokens.color.tokens.map(({ name, value }) => [name, value]),
      [
        ['aubergine', '#211628'],
        ['ice', '#93D9F2'],
        ['filterRating', '{ice}'],
        ['primary', '{ice}'],
        ['background', '{aubergine}'],
        ['surfaceTint', '{ice}'],
      ],
    );
  });

  await t.test("takes each token's job from the theme doc", () => {
    assert.equal(tokens.color.tokens[0].usage, 'Aubergine. The screen.');
    assert.equal(tokens.color.tokens[3].usage, 'Focus.');
    assert.equal(tokens.radius.tokens[1].usage, 'Buttons.');
  });

  await t.test('puts the Material styles in their groups and the app styles in App', () => {
    const groups = Object.fromEntries(tokens.type.groups.map((g) => [g.name, g.styles.map((s) => s.name)]));
    assert.deepEqual(groups.Title, ['titleLarge']);
    assert.deepEqual(groups.App, ['wordmark']);
    assert.deepEqual(tokens.type.groups.at(-1)!.styles[0], {
      name: 'wordmark',
      fontSize: '24px',
      lineHeight: '32px',
      fontWeight: 800,
      letterSpacing: '-0.01em',
      usage: 'The wordmark.',
    });
  });

  await t.test('reads spacing, radii, focus and opacity in px or as numbers', () => {
    assert.deepEqual(tokens.spacing.tokens[0].value, '16px');
    assert.deepEqual(
      tokens.radius.tokens.map(({ name, value }) => [name, value]),
      [
        ['small', '12px'],
        ['button', '14px'],
      ],
    );
    assert.deepEqual(
      [...tokens.focus.tokens, ...tokens.opacity.tokens].map(({ value }) => value),
      ['3px', '4px', '1.05', '2px', '0.75', '0.4', '0.5'],
    );
  });

  await t.test('fails, naming the token, when the theme doc gives it no job', () => {
    assert.throws(() => tokensJson({ ...sources, spacing: 'val lg = 24.dp' }, themeJobs(theme), 'abc123'), /gives lg no job/);
  });
});

await test('vectorToSvg', async (t) => {
  await t.test('draws black strokes in Linen and keeps the stroke attributes', () => {
    const svg = vectorToSvg(`<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">
    <path android:pathData="M1 1h2" android:strokeColor="#FF000000" android:strokeWidth="2.5"
        android:strokeLineCap="round" android:strokeLineJoin="round" />
</vector>`);
    assert.equal(
      svg,
      `<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24">
<path d="M1 1h2" fill="none" stroke="#F6EEE8" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/>
</svg>
`,
    );
  });

  await t.test('keeps fill colours and translated groups', () => {
    const svg = vectorToSvg(`<vector android:width="30dp" android:height="33.64dp" android:viewportWidth="66" android:viewportHeight="74">
    <group android:translateX="1" android:translateY="1">
    <path android:fillColor="#261A30" android:pathData="M0 0Z" />
    </group>
</vector>`);
    assert.match(svg, /<g transform="translate\(1 1\)">\n<path d="M0 0Z" fill="#261A30"\/>\n<\/g>/);
  });
});
