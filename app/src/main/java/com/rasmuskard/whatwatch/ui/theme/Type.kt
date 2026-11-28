package com.rasmuskard.whatwatch.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Typography
import com.rasmuskard.whatwatch.R

private val Archivo =
    archivo(width = 100f, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold)
private val ArchivoCondensed = archivo(width = 75f, FontWeight.SemiBold, FontWeight.Bold)

internal val AppTypography: Typography =
    Typography(
        displayLarge = style(ArchivoCondensed, FontWeight.Bold, 64.sp, 72.sp),
        displayMedium = style(ArchivoCondensed, FontWeight.Bold, 52.sp, 60.sp),
        displaySmall = style(ArchivoCondensed, FontWeight.Bold, 40.sp, 44.sp),
        headlineLarge = style(ArchivoCondensed, FontWeight.SemiBold, 32.sp, 36.sp),
        headlineMedium = style(ArchivoCondensed, FontWeight.SemiBold, 28.sp, 32.sp),
        headlineSmall = style(ArchivoCondensed, FontWeight.SemiBold, 24.sp, 28.sp),
        titleLarge = style(Archivo, FontWeight.SemiBold, 20.sp, 28.sp),
        titleMedium = style(Archivo, FontWeight.SemiBold, 16.sp, 24.sp),
        titleSmall = style(Archivo, FontWeight.SemiBold, 14.sp, 20.sp),
        bodyLarge = style(Archivo, FontWeight.Normal, 16.sp, 24.sp),
        bodyMedium = style(Archivo, FontWeight.Normal, 14.sp, 20.sp),
        bodySmall = style(Archivo, FontWeight.Normal, 12.sp, 16.sp),
        labelLarge = style(Archivo, FontWeight.SemiBold, 14.sp, 20.sp),
        labelMedium = style(Archivo, FontWeight.SemiBold, 12.sp, 16.sp),
        labelSmall = style(Archivo, FontWeight.Medium, 12.sp, 16.sp),
    )

private fun archivo(width: Float, vararg weights: FontWeight) =
    FontFamily(
        weights.map {
          Font(
              R.font.archivo,
              it,
              variationSettings =
                  FontVariation.Settings(
                      FontVariation.weight(it.weight),
                      FontVariation.width(width),
                  ),
          )
        },
    )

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
