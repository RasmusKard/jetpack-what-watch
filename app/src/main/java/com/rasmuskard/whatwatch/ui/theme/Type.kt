package com.rasmuskard.whatwatch.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Typography
import com.rasmuskard.whatwatch.R

private val AtkinsonHyperlegibleNext =
    FontFamily(
        listOf(FontWeight.Normal, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold).map {
          Font(
              R.font.atkinson_hyperlegible_next,
              it,
              variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)),
          )
        },
    )

internal val AppTypography: Typography =
    Typography(
        displayLarge = style(AtkinsonHyperlegibleNext, FontWeight.Bold, 48.sp, 64.sp),
        displayMedium = style(AtkinsonHyperlegibleNext, FontWeight.Bold, 40.sp, 52.sp),
        displaySmall = style(AtkinsonHyperlegibleNext, FontWeight.Bold, 32.sp, 44.sp),
        headlineLarge = style(AtkinsonHyperlegibleNext, FontWeight.Bold, 30.sp, 40.sp),
        headlineMedium = style(AtkinsonHyperlegibleNext, FontWeight.Bold, 26.sp, 36.sp),
        headlineSmall = style(AtkinsonHyperlegibleNext, FontWeight.Bold, 22.sp, 32.sp),
        titleLarge = style(AtkinsonHyperlegibleNext, FontWeight.Bold, 20.sp, 28.sp),
        titleMedium = style(AtkinsonHyperlegibleNext, FontWeight.SemiBold, 18.sp, 24.sp),
        titleSmall = style(AtkinsonHyperlegibleNext, FontWeight.SemiBold, 16.sp, 24.sp),
        bodyLarge = style(AtkinsonHyperlegibleNext, FontWeight.Normal, 18.sp, 28.sp),
        bodyMedium = style(AtkinsonHyperlegibleNext, FontWeight.Normal, 16.sp, 24.sp),
        bodySmall = style(AtkinsonHyperlegibleNext, FontWeight.Normal, 14.sp, 20.sp),
        labelLarge = style(AtkinsonHyperlegibleNext, FontWeight.SemiBold, 16.sp, 24.sp),
        labelMedium = style(AtkinsonHyperlegibleNext, FontWeight.SemiBold, 14.sp, 20.sp),
        labelSmall = style(AtkinsonHyperlegibleNext, FontWeight.Bold, 12.sp, 16.sp),
    )

/** Text styles the boards use that [AppTypography] has no slot for. */
object AppTextStyles {
  /** The Roll window's label. */
  val roll = style(AtkinsonHyperlegibleNext, FontWeight.Bold, 28.sp, 40.sp)

  /** A fact's value, such as a title's rating, and a reel's value too long for `displaySmall`. */
  val factValue = style(AtkinsonHyperlegibleNext, FontWeight.Bold, 24.sp, 32.sp)

  /** The what.watch wordmark in the header. */
  val wordmark =
      style(AtkinsonHyperlegibleNext, FontWeight.ExtraBold, 24.sp, 32.sp)
          .copy(letterSpacing = (-0.01).em)

  /** A source credit under an image, such as "Poster from TMDB". */
  val attribution = style(AtkinsonHyperlegibleNext, FontWeight.Normal, 12.sp, 16.sp)
}

private fun style(family: FontFamily, weight: FontWeight, size: TextUnit, lineHeight: TextUnit) =
    TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size,
        lineHeight = lineHeight,
        lineHeightStyle =
            LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        fontFeatureSettings = "tnum",
    )
