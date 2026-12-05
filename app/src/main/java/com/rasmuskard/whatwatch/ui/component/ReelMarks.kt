package com.rasmuskard.whatwatch.ui.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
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
): Modifier = drawBehind { if (!filled) dashedOutline(shape, colors.borderVariant) }

private fun DrawScope.dashedOutline(shape: Shape, color: Color) {
  val width = OutlineWidth.toPx()
  inset(width / 2) {
    drawOutline(
        shape.createOutline(size, layoutDirection, this),
        color,
        style =
            Stroke(
                width,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(DashOn.toPx(), DashOff.toPx())),
            ),
    )
  }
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
