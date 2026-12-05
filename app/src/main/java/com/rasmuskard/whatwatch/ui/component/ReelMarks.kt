package com.rasmuskard.whatwatch.ui.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
private val SprocketWidth = 5.dp
private val SprocketHeight = 8.dp
private val SprocketInset = 7.dp
private val SprocketPitch = 16.dp
private val SprocketMargin = 24.dp
private val SprocketCorner = 1.5.dp

/**
 * What tells a reel's state apart beyond its fill: a dashed Dusk outline when it is not [inEffect],
 * and, when it is and [sprockets] is set, sprocket holes down both edges like film.
 */
internal fun Modifier.reelMarks(
    inEffect: Boolean,
    shape: Shape,
    colors: ColorScheme,
    sprockets: Boolean,
): Modifier = drawBehind {
  when {
    !inEffect -> dashedOutline(shape, colors.borderVariant)
    sprockets -> sprocketHoles(colors.background)
  }
}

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

private fun DrawScope.sprocketHoles(color: Color) {
  val hole = Size(SprocketWidth.toPx(), SprocketHeight.toPx())
  val pitch = SprocketPitch.toPx()
  val top = SprocketMargin.toPx()
  val count = ((size.height - 2 * top - hole.height) / pitch).toInt() + 1
  val inset = SprocketInset.toPx()
  val corner = CornerRadius(SprocketCorner.toPx())
  for (i in 0 until count) {
    for (x in listOf(inset, size.width - inset - hole.width)) {
      drawRoundRect(color, Offset(x, top + i * pitch), hole, corner)
    }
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
