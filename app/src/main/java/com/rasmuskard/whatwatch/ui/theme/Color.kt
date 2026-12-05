package com.rasmuskard.whatwatch.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.tv.material3.ColorScheme
import androidx.tv.material3.darkColorScheme

/** Every colour the app draws. `docs/theme.md` gives each one its job. */
object Palette {
  val Aubergine = Color(color = 0xFF211628)
  val Plum = Color(color = 0xFF34243F)
  val Linen = Color(color = 0xFFF6EEE8)
  val Heather = Color(color = 0xFFC4B3CA)
  val Dusk = Color(color = 0xFF8A7894)
  val Ice = Color(color = 0xFF93D9F2)
  val Apricot = Color(color = 0xFFF3B07C)
  val Lilac = Color(color = 0xFFC9A7F2)
  val Gold = Color(color = 0xFFF2C14E)
  val Leaf = Color(color = 0xFF8CD67F)
  val Rose = Color(color = 0xFFF28BA8)
  val Black = Color(color = 0xFF000000)
}

/** Each filter's colour, for its icon and, while the filter narrows the roll, its value. */
object FilterColors {
  val Type = Palette.Lilac
  val Rating = Palette.Gold
  val Year = Palette.Leaf
  val Votes = Palette.Rose
  val Genres = Palette.Apricot
}

internal val AppColorScheme: ColorScheme =
    with(Palette) {
      darkColorScheme(
          primary = Ice,
          onPrimary = Aubergine,
          primaryContainer = Linen,
          onPrimaryContainer = Aubergine,
          inversePrimary = Plum,
          secondary = Heather,
          onSecondary = Aubergine,
          secondaryContainer = Plum,
          onSecondaryContainer = Linen,
          tertiary = Apricot,
          onTertiary = Aubergine,
          tertiaryContainer = Aubergine,
          onTertiaryContainer = Heather,
          background = Aubergine,
          onBackground = Linen,
          surface = Plum,
          onSurface = Linen,
          surfaceVariant = Plum,
          onSurfaceVariant = Heather,
          surfaceTint = Ice,
          inverseSurface = Linen,
          inverseOnSurface = Aubergine,
          error = Rose,
          onError = Aubergine,
          errorContainer = Plum,
          onErrorContainer = Linen,
          border = Heather,
          borderVariant = Dusk,
          scrim = Black,
      )
    }
