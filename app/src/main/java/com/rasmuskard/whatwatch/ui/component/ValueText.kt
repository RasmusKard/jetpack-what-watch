package com.rasmuskard.whatwatch.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text

private const val TENTHS_PER_POINT = 10.0

internal val TemplatePlaceholder = Regex("""%(\d+)\$([^a-zA-Z%]*[a-zA-Z])""")

/** A rating given in tenths, such as 75, with one decimal as the default locale writes it. */
internal fun ratingText(tenths: Int): String = "%.1f".format(tenths / TENTHS_PER_POINT)

/**
 * A filter value such as "5.0 or more": the numbers in a strong style and the words around them
 * quieter. [text] comes from [valueText].
 */
@Composable
internal fun ValueText(text: AnnotatedString, modifier: Modifier = Modifier) {
  Text(text, modifier, style = MaterialTheme.typography.titleMedium)
}

/**
 * [template], a string resource with `%1$s`-style placeholders, filled from [args]. The words
 * around the placeholders are quiet; a template without placeholders, such as "Any", is quiet
 * whole.
 */
@Composable
internal fun valueText(template: String, vararg args: Any): AnnotatedString {
  val quiet = MaterialTheme.typography.bodySmall.toSpanStyle()
  return quietAround(template, args, quiet)
}

private fun quietAround(template: String, args: Array<out Any>, quiet: SpanStyle) =
    buildAnnotatedString {
      var end = 0
      TemplatePlaceholder.findAll(template).forEach { match ->
        withStyle(quiet) { append(template.substring(end, match.range.first)) }
        val (position, conversion) = match.destructured
        append("%$conversion".format(args[position.toInt() - 1]))
        end = match.range.last + 1
      }
      withStyle(quiet) { append(template.substring(end)) }
    }
