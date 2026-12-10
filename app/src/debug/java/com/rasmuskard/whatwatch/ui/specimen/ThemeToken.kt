package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.tv.material3.ColorScheme
import androidx.tv.material3.Shapes
import androidx.tv.material3.Typography
import com.rasmuskard.whatwatch.ui.theme.AppTextStyles
import com.rasmuskard.whatwatch.ui.theme.ButtonShape
import com.rasmuskard.whatwatch.ui.theme.FilterColors
import com.rasmuskard.whatwatch.ui.theme.Palette
import com.rasmuskard.whatwatch.ui.theme.Spacing

internal class ThemeToken<T>(val name: String, val value: T)

/** Every colour role of the scheme, each role next to its `on` role. */
internal fun ColorScheme.colorRoles(): List<ThemeToken<Color>> =
    tokens(Long::class.javaPrimitiveType) { Color((it as Long).toULong()) }
        .sortedWith(
            compareBy({ it.name.removePrefix("on").lowercase() }, { it.name.startsWith("on") }),
        )

/** Every colour of [Palette], then each filter's colour, each group by name. */
internal fun paletteColors(): List<ThemeToken<Color>> =
    listOf(Palette, FilterColors).flatMap { colors ->
      val prefix = if (colors === FilterColors) "filter " else ""
      colors
          .tokens(Long::class.javaPrimitiveType) { Color((it as Long).toULong()) }
          .sortedBy { it.name }
          .map {
            ThemeToken(prefix + it.name, it.value)
          }
    }

/** Every text style, with those of [AppTextStyles], largest font size first. */
internal fun Typography.textStyles(): List<ThemeToken<TextStyle>> =
    (tokens(TextStyle::class.java) { it as TextStyle } +
            AppTextStyles.tokens(TextStyle::class.java) { it as TextStyle })
        .sortedWith(compareBy({ -it.value.fontSize.value }, { it.name }))

/** Every shape, with [ButtonShape], smallest corner first when drawn at [sampleSize]. */
internal fun Shapes.cornerShapes(sampleSize: DpSize): List<ThemeToken<CornerBasedShape>> =
    (tokens(CornerBasedShape::class.java) { it as CornerBasedShape } +
            ThemeToken<CornerBasedShape>("button", ButtonShape))
        .sortedWith(
            compareBy(
                {
                  it.value.topStart.toPx(
                      Size(sampleSize.width.value, sampleSize.height.value),
                      Density(1f),
                  )
                },
                { it.name },
            ),
        )

/** Every step of [Spacing], smallest first. */
internal fun spacingSteps(): List<ThemeToken<Dp>> =
    Spacing.tokens(Float::class.javaPrimitiveType) { Dp(it as Float) }
        .sortedWith(compareBy({ it.value }, { it.name }))

private fun <T> Any.tokens(type: Class<*>?, value: (Any) -> T): List<ThemeToken<T>> =
    javaClass.methods
        .filter { it.name.startsWith("get") && it.parameterCount == 0 && it.returnType == type }
        .map {
          ThemeToken(
              name =
                  it.name
                      .removePrefix("get")
                      .substringBefore('-')
                      .replaceFirstChar(Char::lowercaseChar),
              value = value(it.invoke(this)),
          )
        }
