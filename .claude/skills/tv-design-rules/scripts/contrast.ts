#!/usr/bin/env node
const usage = `Print the WCAG 2.2 contrast ratio of text and background colour pairs.

Usage: node contrast.ts TEXT BACKGROUND [TEXT BACKGROUND ...]

Colours are hex: RRGGBB, or AARRGGBB as in Compose's Color(0xAARRGGBB). A text colour
with alpha is blended over its background on the 8-bit values first. Backgrounds must
be opaque. Each line gives the ratio and whether it meets 4.5:1 (body text) and
3:1 (large text, and focus indicators against adjacent colours).`;

if (import.meta.main) {
  const args = process.argv.slice(2);
  if (args.length === 0 || args.length % 2) {
    console.error(usage);
    process.exit(1);
  }
  try {
    for (let i = 0; i < args.length; i += 2) {
      const [text, background] = [args[i], args[i + 1]];
      const ratio = contrastRatio(text, background);
      const body = ratio >= 4.5 ? 'pass' : 'FAIL';
      const large = ratio >= 3 ? 'pass' : 'FAIL';
      console.log(`${text} on ${background}: ${ratio.toFixed(2)}:1  body 4.5:1 ${body}  large/focus 3:1 ${large}`);
    }
  } catch (error) {
    console.error((error as Error).message);
    process.exit(1);
  }
}

/** Returns the contrast ratio of `text` over `background`; throws for a malformed colour or a translucent background. */
export function contrastRatio(text: string, background: string): number {
  const [textAlpha, textRgb] = parse(text);
  const [backgroundAlpha, backgroundRgb] = parse(background);
  if (backgroundAlpha < 1) throw new Error(`${background}: background must be opaque`);
  const shown = textRgb.map((t, i) => Math.round(t * textAlpha + backgroundRgb[i] * (1 - textAlpha)));
  const [lighter, darker] = [relativeLuminance(shown), relativeLuminance(backgroundRgb)].sort((a, b) => b - a);
  return (lighter + 0.05) / (darker + 0.05);
}

function parse(hex: string): [alpha: number, rgb: number[]] {
  const digits = hex.replace(/^#/, '').replace(/^0x/, '');
  if (!/^[0-9a-f]{6}([0-9a-f]{2})?$/i.test(digits)) throw new Error(`${hex}: expected RRGGBB or AARRGGBB`);
  const value = parseInt(digits, 16);
  const alpha = digits.length === 8 ? Math.floor(value / 2 ** 24) / 255 : 1;
  return [alpha, [16, 8, 0].map((shift) => (value >> shift) & 0xff)];
}

function relativeLuminance([r, g, b]: number[]): number {
  const linear = (channel: number) => {
    const c = channel / 255;
    return c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
  };
  return 0.2126 * linear(r) + 0.7152 * linear(g) + 0.0722 * linear(b);
}
