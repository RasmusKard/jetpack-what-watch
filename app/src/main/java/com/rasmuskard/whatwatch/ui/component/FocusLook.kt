package com.rasmuskard.whatwatch.ui.component

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import com.rasmuskard.whatwatch.ui.theme.Palette

internal const val FOCUSED_SCALE = 1.05f

internal val FocusRingWidth = 3.dp
internal val FocusRingGap = 4.dp
internal val OutlineWidth = 2.dp
private const val FOCUS_MILLIS = 300
private const val UNFOCUS_MILLIS = 500
private const val PRESS_MILLIS = 120

/**
 * How far the focus look draws past each edge of an element [extent] long, along that axis: the
 * ring, its gap and the focused scale's growth. A container that clips must leave this much room
 * between its clip and each focusable inside it.
 */
internal fun focusReach(extent: Dp): Dp =
    (FocusRingGap + FocusRingWidth) * FOCUSED_SCALE + extent * ((FOCUSED_SCALE - 1) / 2)

/** [focusReach] across a one-line control, such as a button, chip or filter value, up to 64 dp. */
internal val ControlFocusReach = focusReach(64.dp)

internal class FocusedInView(private val room: Float) : BringIntoViewSpec {
  override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
    val start = offset - room
    val end = offset + size + room
    return when {
      start < 0 || end - start > containerSize -> start
      end > containerSize -> end - containerSize
      else -> 0f
    }
  }
}

internal data class RestLook(val container: Color, val content: Color, val outline: Color)

/**
 * The scale to give tv-material for its focused state: [FOCUSED_SCALE] while this window has input
 * focus, else 1.
 */
@Composable
internal fun focusedScale(): Float =
    if (LocalWindowInfo.current.isWindowFocused) FOCUSED_SCALE else 1f

/**
 * tv-material scales the element itself when given [FOCUSED_SCALE], inside its own bounds; this
 * draws the ring outside them and scales it along with the same timing, so focus search and layout
 * still see the unscaled bounds. The ring shows only while the element's window has input focus.
 * Focus is read from the focus target that follows this modifier, not from [interactionSource],
 * which drops the focus of an element focused in the frame it is composed.
 */
@Composable
internal fun focusRing(interactionSource: InteractionSource, shape: Shape): Modifier {
  var elementFocused by remember { mutableStateOf(false) }
  val focused = elementFocused && LocalWindowInfo.current.isWindowFocused
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by
      animateFloatAsState(
          targetValue = if (focused && !pressed) FOCUSED_SCALE else 1f,
          animationSpec =
              tween(
                  durationMillis =
                      when {
                        pressed -> PRESS_MILLIS
                        focused -> FOCUS_MILLIS
                        else -> UNFOCUS_MILLIS
                      },
                  easing = LinearOutSlowInEasing,
              ),
          label = "focus-ring-scale",
      )
  return Modifier.onFocusChanged { elementFocused = it.isFocused }
      .drawWithCache {
        val offset = (FocusRingGap + FocusRingWidth / 2).toPx()
        val grown = Size(size.width + 2 * offset, size.height + 2 * offset)
        val ring =
            GrownShape(shape, FocusRingGap + FocusRingWidth / 2)
                .createOutline(grown, layoutDirection, this)
        val stroke = Stroke(FocusRingWidth.toPx())
        onDrawWithContent {
          drawContent()
          if (focused) {
            scale(scale) { inset(-offset) { drawOutline(ring, Palette.Ice, style = stroke) } }
          }
        }
      }
}

/** A 2 dp outline drawn inside the element's edge, like a CSS border. */
internal fun outline(color: Color, shape: Shape): Border {
  val centre = -OutlineWidth / 2
  return Border(
      BorderStroke(OutlineWidth, color),
      inset = centre,
      shape = GrownShape(shape, centre),
  )
}

private class GrownShape(private val shape: Shape, private val by: Dp) : Shape {
  override fun createOutline(
      size: Size,
      layoutDirection: LayoutDirection,
      density: Density,
  ): Outline {
    val px = with(density) { by.toPx() }
    val element = Size(size.width - 2 * px, size.height - 2 * px)
    val corners =
        when (val outline = shape.createOutline(element, layoutDirection, density)) {
          is Outline.Rounded -> outline.roundRect
          is Outline.Rectangle -> RoundRect(outline.rect)
          is Outline.Generic -> return shape.createOutline(size, layoutDirection, density)
        }
    fun CornerRadius.grown() = CornerRadius((x + px).coerceAtLeast(0f), (y + px).coerceAtLeast(0f))
    return Outline.Rounded(
        RoundRect(
            left = 0f,
            top = 0f,
            right = size.width,
            bottom = size.height,
            topLeftCornerRadius = corners.topLeftCornerRadius.grown(),
            topRightCornerRadius = corners.topRightCornerRadius.grown(),
            bottomRightCornerRadius = corners.bottomRightCornerRadius.grown(),
            bottomLeftCornerRadius = corners.bottomLeftCornerRadius.grown(),
        ),
    )
  }
}
