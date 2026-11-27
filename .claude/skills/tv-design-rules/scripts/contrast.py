#!/usr/bin/env python3
"""Print the WCAG 2.2 contrast ratio of text and background colour pairs.

Usage: python3 -I contrast.py TEXT BACKGROUND [TEXT BACKGROUND ...]
       python3 -I contrast.py --self-test

Colours are hex: RRGGBB, or AARRGGBB as in Compose's Color(0xAARRGGBB). A text colour
with alpha is blended over its background on the 8-bit values first. Backgrounds must
be opaque. Each line gives the ratio and whether it meets 4.5:1 (body text) and
3:1 (large text, and focus indicators against adjacent colours).
"""
import sys


def parse(hex_colour):
    digits = hex_colour.removeprefix("#").removeprefix("0x")
    if len(digits) not in (6, 8):
        raise ValueError(f"{hex_colour}: expected RRGGBB or AARRGGBB")
    value = int(digits, 16)
    alpha = (value >> 24) / 255 if len(digits) == 8 else 1.0
    return alpha, [(value >> shift) & 0xFF for shift in (16, 8, 0)]


def relative_luminance(rgb):
    def linear(channel):
        c = channel / 255
        return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4

    r, g, b = (linear(c) for c in rgb)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def contrast_ratio(text, background):
    text_alpha, text_rgb = parse(text)
    background_alpha, background_rgb = parse(background)
    if background_alpha < 1:
        raise ValueError(f"{background}: background must be opaque")
    shown = [round(t * text_alpha + b * (1 - text_alpha)) for t, b in zip(text_rgb, background_rgb)]
    lighter, darker = sorted((relative_luminance(shown), relative_luminance(background_rgb)), reverse=True)
    return (lighter + 0.05) / (darker + 0.05)


def self_test():
    assert round(contrast_ratio("000000", "FFFFFF"), 2) == 21.0
    assert round(contrast_ratio("FFFFFF", "000000"), 2) == 21.0
    assert contrast_ratio("777777", "777777") == 1.0
    assert contrast_ratio("00FFFFFF", "123456") == 1.0
    assert contrast_ratio("FF000000", "FFFFFF") == contrast_ratio("000000", "FFFFFF")
    print("self-test passed")


if __name__ == "__main__":
    args = sys.argv[1:]
    if args == ["--self-test"]:
        self_test()
        sys.exit(0)
    if not args or len(args) % 2:
        sys.exit(__doc__)
    for text, background in zip(args[::2], args[1::2]):
        ratio = contrast_ratio(text, background)
        body = "pass" if ratio >= 4.5 else "FAIL"
        large = "pass" if ratio >= 3 else "FAIL"
        print(f"{text} on {background}: {ratio:.2f}:1  body 4.5:1 {body}  large/focus 3:1 {large}")
