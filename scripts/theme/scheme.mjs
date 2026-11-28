import { registerHooks } from 'node:module';

export const seed = '#6750A4';

export const colorKtPath = new URL(
  '../../app/src/main/java/com/rasmuskard/whatwatch/ui/theme/Color.kt',
  import.meta.url,
);

// The package's 0.4.0 build imports some of its own files without the `.js` extension, which Node
// rejects: https://github.com/material-foundation/material-color-utilities/issues/195
registerHooks({
  resolve(specifier, context, nextResolve) {
    try {
      return nextResolve(specifier, context);
    } catch (error) {
      if (error.code !== 'ERR_MODULE_NOT_FOUND' || !specifier.startsWith('.')) throw error;
      return nextResolve(`${specifier}.js`, context);
    }
  },
});

const { DynamicScheme, Hct, Variant, argbFromHex, hexFromArgb } = await import(
  '@material/material-color-utilities'
);

const tvRoles = {
  primary: 'primary',
  onPrimary: 'onPrimary',
  primaryContainer: 'primaryContainer',
  onPrimaryContainer: 'onPrimaryContainer',
  inversePrimary: 'inversePrimary',
  secondary: 'secondary',
  onSecondary: 'onSecondary',
  secondaryContainer: 'secondaryContainer',
  onSecondaryContainer: 'onSecondaryContainer',
  tertiary: 'tertiary',
  onTertiary: 'onTertiary',
  tertiaryContainer: 'tertiaryContainer',
  onTertiaryContainer: 'onTertiaryContainer',
  background: 'background',
  onBackground: 'onBackground',
  surface: 'surface',
  onSurface: 'onSurface',
  surfaceVariant: 'surfaceVariant',
  onSurfaceVariant: 'onSurfaceVariant',
  surfaceTint: 'surfaceTint',
  inverseSurface: 'inverseSurface',
  inverseOnSurface: 'inverseOnSurface',
  error: 'error',
  onError: 'onError',
  errorContainer: 'errorContainer',
  onErrorContainer: 'onErrorContainer',
  border: 'outline',
  borderVariant: 'outlineVariant',
  scrim: 'scrim',
};

/**
 * Returns the Material 3 colour roles the Theme Builder shows for a seed: its default "Tonal Spot"
 * scheme at standard contrast, as `#RRGGBB` strings keyed by Material role name.
 */
export function materialRoles(seedHex, isDark) {
  const scheme = new DynamicScheme({
    sourceColorHct: Hct.fromInt(argbFromHex(seedHex)),
    variant: Variant.TONAL_SPOT,
    contrastLevel: 0,
    isDark,
    specVersion: '2021',
  });
  return new Proxy({}, { get: (_, role) => hexFromArgb(scheme[role]).toUpperCase() });
}

/** Returns the source of `Color.kt`: the dark tv-material colour scheme for {@link seed}. */
export function colorKt() {
  const roles = materialRoles(seed, true);
  const args = Object.entries(tvRoles)
    .map(([tvRole, role]) => `        ${tvRole} = Color(0xFF${roles[role].slice(1)}),\n`)
    .join('');
  return `// MagicNumber is style-only here: every literal is a colour that its argument names.
@file:Suppress("MagicNumber")

package com.rasmuskard.whatwatch.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.tv.material3.ColorScheme
import androidx.tv.material3.darkColorScheme

internal val AppColorScheme: ColorScheme =
    darkColorScheme(
${args}    )
`;
}
