package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.ui.theme.AppTextStyles
import com.rasmuskard.whatwatch.ui.theme.Spacing

val ReelMinHeight = 240.dp
val ReelMinWidth = 116.dp

private val CaptionIconSize = 18.dp
private val TypeIconSize = 40.dp
private const val WIDEST_NUMBER = 5

/** One line of a reel's value: a number, or the words around one. */
internal class ReelLine(val text: String, val isNumber: Boolean)

/**
 * [template], a string resource with `%1$s`-style placeholders, as reel lines: each placeholder
 * becomes the number from [numbers] at its position, whatever its conversion, and each run of words
 * between them its own line. A template without placeholders, such as "Any", is one line of words.
 */
internal fun reelLines(template: String, numbers: List<String>): List<ReelLine> = buildList {
  var end = 0
  fun words(until: Int) {
    template
        .substring(end, until)
        .trim()
        .takeIf { it.isNotEmpty() }
        ?.let { add(ReelLine(it, false)) }
  }
  TemplatePlaceholder.findAll(template).forEach { match ->
    words(match.range.first)
    add(ReelLine(numbers[match.groupValues[1].toInt() - 1], isNumber = true))
    end = match.range.last + 1
  }
  words(template.length)
}

/** A filter's [caption] and [icon], and whether it is [inEffect]: whether it narrows the roll. */
internal data class ReelLook(val caption: String, val icon: FilterIcon, val inEffect: Boolean)

/**
 * A filter as a tall window with its icon and caption at the top and [content], centred, below. A
 * filter in effect narrows the roll: a window with a solid outline and sprocket holes down both
 * edges, its content in the filter's colour. Any other filter is a dashed outline on no fill. A
 * centre press calls [onClick]. Unless given a size, it is [ReelMinWidth] wide and at least
 * [ReelMinHeight] tall.
 */
@Composable
internal fun Reel(
    look: ReelLook,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
  val (caption, icon, inEffect) = look
  val shape = MaterialTheme.shapes.large
  val colors = MaterialTheme.colorScheme
  val ink = if (inEffect) icon.hue else colors.onSurface
  Window(WindowLook(inEffect, shape, ink), onClick, modifier) {
    Column(
        Modifier.fillMaxSize()
            .reelMarks(inEffect, shape, colors, sprockets = true)
            .padding(vertical = Spacing.md, horizontal = Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
          horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
          verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
            painterResource(icon.drawable),
            contentDescription = null,
            Modifier.size(CaptionIconSize),
            tint = icon.hue,
        )
        Text(
            caption,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
      }
      Column(
          Modifier.weight(1f).fillMaxWidth(),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
          content = content,
      )
    }
  }
}

/** A reel's value: its numbers large, in the reel's colour, and the words between them quiet. */
@Composable
internal fun ReelValue(lines: List<ReelLine>) {
  lines.forEach { line ->
    if (line.isNumber) {
      Text(
          line.text,
          style =
              if (line.text.length <= WIDEST_NUMBER) MaterialTheme.typography.displaySmall
              else AppTextStyles.factValue,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
      )
    } else {
      ReelWords(line.text, MaterialTheme.typography.bodySmall)
    }
  }
}

/** A reel's value that narrows nothing, such as "Any genre". */
@Composable
internal fun ReelAny(text: String) {
  ReelWords(text, MaterialTheme.typography.titleMedium)
}

@Composable
private fun ReelWords(text: String, style: TextStyle) {
  Text(
      text,
      style = style,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
  )
}

enum class HalfSide {
  Start,
  End,
}

/**
 * One kind of title, such as Movies, as the [side] half of the Type window. Selected, which [look]
 * gives as in effect, it is a window with the kind's icon in the Type colour; off, a dashed outline
 * with the icon slashed. A centre press calls [onClick]. A screen reader hears whether it is
 * selected.
 */
@Composable
internal fun TypeHalf(
    look: ReelLook,
    side: HalfSide,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val (label, icon, selected) = look
  val shape = halfShape(side)
  val colors = MaterialTheme.colorScheme
  val ink = if (selected) icon.hue else colors.onSurfaceVariant
  Window(
      WindowLook(selected, shape, ink),
      onClick,
      modifier.semantics { this.selected = selected },
  ) {
    Column(
        Modifier.fillMaxSize()
            .reelMarks(selected, shape, colors, sprockets = false)
            .padding(vertical = Spacing.md, horizontal = Spacing.xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
          label,
          style = MaterialTheme.typography.labelMedium,
          color = colors.onSurfaceVariant,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
      )
      Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
        SlashableIcon(icon.drawable, slashed = !selected, cut = colors.background, TypeIconSize)
      }
    }
  }
}

/**
 * [drawable] at [size] in the content colour, with a slash across it when [slashed]. The slash cuts
 * the icon in [cut], the colour behind it, so it reads apart from the icon's own strokes.
 */
@Composable
internal fun SlashableIcon(
    @DrawableRes drawable: Int,
    slashed: Boolean,
    cut: Color,
    size: Dp = FilterIconSize,
) {
  val ink = LocalContentColor.current
  Icon(
      painterResource(drawable),
      contentDescription = null,
      Modifier.size(size).then(if (slashed) Modifier.slash(ink, cut) else Modifier),
  )
}

@Composable
@ReadOnlyComposable
private fun halfShape(side: HalfSide): CornerBasedShape {
  val outer = MaterialTheme.shapes.large
  val inner = MaterialTheme.shapes.extraSmall
  return when (side) {
    HalfSide.Start -> outer.copy(topEnd = inner.topEnd, bottomEnd = inner.bottomEnd)
    HalfSide.End -> outer.copy(topStart = inner.topStart, bottomStart = inner.bottomStart)
  }
}

/** A window when [inEffect], else no fill, in [shape] with [ink] as the content colour. */
private class WindowLook(val inEffect: Boolean, val shape: Shape, val ink: Color)

/** The focus stop every reel and half shares. */
@Composable
private fun Window(
    look: WindowLook,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val ink = look.ink
  val rest =
      if (look.inEffect) RestLook(colors.surface, ink, colors.border)
      else RestLook(Color.Transparent, ink, Color.Transparent)
  FocusButton(
      onClick,
      ButtonLook(rest, look.shape, PaddingValues()),
      modifier
          .width(IntrinsicSize.Min)
          .height(IntrinsicSize.Min)
          .defaultMinSize(ReelMinWidth, ReelMinHeight),
  ) {
    content()
  }
}
