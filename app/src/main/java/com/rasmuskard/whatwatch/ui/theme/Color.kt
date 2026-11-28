// MagicNumber is style-only here: every literal is a colour that its argument names.
@file:Suppress("MagicNumber")

package com.rasmuskard.whatwatch.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.tv.material3.ColorScheme
import androidx.tv.material3.darkColorScheme

internal val AppColorScheme: ColorScheme =
    darkColorScheme(
        primary = Color(0xFFCFBDFE),
        onPrimary = Color(0xFF36275D),
        primaryContainer = Color(0xFF4D3D75),
        onPrimaryContainer = Color(0xFFE9DDFF),
        inversePrimary = Color(0xFF65558F),
        secondary = Color(0xFFCBC2DB),
        onSecondary = Color(0xFF332D41),
        secondaryContainer = Color(0xFF4A4458),
        onSecondaryContainer = Color(0xFFE8DEF8),
        tertiary = Color(0xFFEFB8C8),
        onTertiary = Color(0xFF4A2532),
        tertiaryContainer = Color(0xFF633B48),
        onTertiaryContainer = Color(0xFFFFD9E3),
        background = Color(0xFF141218),
        onBackground = Color(0xFFE6E0E9),
        surface = Color(0xFF141218),
        onSurface = Color(0xFFE6E0E9),
        surfaceVariant = Color(0xFF49454E),
        onSurfaceVariant = Color(0xFFCAC4CF),
        surfaceTint = Color(0xFFCFBDFE),
        inverseSurface = Color(0xFFE6E0E9),
        inverseOnSurface = Color(0xFF322F35),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        border = Color(0xFF948F99),
        borderVariant = Color(0xFF49454E),
        scrim = Color(0xFF000000),
    )
