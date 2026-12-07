package com.rasmuskard.whatwatch.ui.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ColorScheme

private val OutlineWidth = 2.dp
private val DashOn = 4.dp
private val DashOff = 2.dp

/**
 * What tells a reel's state apart beyond its fill: a dashed Dusk outline when it is not [filled].
 */
internal fun Modifier.reelMarks(
    filled: Boolean,
    shape: Shape,
    colors: ColorScheme,
): Modifier = if (filled) this else dashedOutline(shape, colors.borderVariant)

/**
 * A 2 dp dashed outline in [color] inside [shape]'s edge. When [clippedToShape], the element clips
 * to [shape] before this draws, and the dashes run along the edge itself.
 */
internal fun Modifier.dashedOutline(
    shape: Shape,
    color: Color,
    clippedToShape: Boolean = false,
): Modifier = drawWithCache {
  val width = OutlineWidth.toPx()
  val inset = if (clippedToShape) 0f else width / 2
  val outline =
      shape.createOutline(
          Size(size.width - 2 * inset, size.height - 2 * inset),
          layoutDirection,
          this,
      )
  val stroke =
      Stroke(
          if (clippedToShape) width * 2 else width,
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(DashOn.toPx(), DashOff.toPx())),
      )
  onDrawBehind { inset(inset) { drawOutline(outline, color, style = stroke) } }
}

/** A slash across an icon in [ink], cut out of it in [cut], the colour behind the icon. */
internal fun Modifier.slash(ink: Color, cut: Color) = drawWithContent {
  drawContent()
  val unit = size.width / ICON_GRID
  val from = Offset(SLASH_START * unit, SLASH_START * unit)
  val to = Offset(SLASH_END * unit, SLASH_END * unit)
  drawLine(cut, from, to, SLASH_CUT_WIDTH * unit, StrokeCap.Round)
  drawLine(ink, from, to, SLASH_WIDTH * unit, StrokeCap.Round)
}

private const val ICON_GRID = 24f
private const val SLASH_START = 3f
private const val SLASH_END = 21f
private const val SLASH_CUT_WIDTH = 6f
private const val SLASH_WIDTH = 2.5f
