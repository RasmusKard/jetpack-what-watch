package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import coil3.compose.AsyncImage
import com.rasmuskard.whatwatch.BuildConfig
import com.rasmuskard.whatwatch.ui.theme.Spacing
import java.time.LocalDate
import java.time.ZoneOffset

private const val COLUMNS = 4
private const val POSTER_HEIGHT_PER_WIDTH = 3f / 2f
private const val WALL_ALPHA = 0.5f
private val PosterCorner = 8.dp

internal const val POSTER_WALL_TAG = "poster wall"

/**
 * A dimmed wall of posters, drawn as decoration behind a screen's content: it takes no focus and
 * says nothing to a screen reader. It fills its bounds with the API's wall for the current UTC day,
 * and with placeholder posters while that image loads and when it fails.
 */
@Composable
fun PosterWall(modifier: Modifier = Modifier) {
  val imageUrl = remember {
    "${BuildConfig.API_BASE_URL}/rpc/poster_wall?day=${LocalDate.now(ZoneOffset.UTC)}"
  }
  val colors = MaterialTheme.colorScheme
  val placeholderColors =
      listOf(
          colors.surfaceVariant,
          colors.border,
          colors.tertiaryContainer,
          colors.tertiary,
      )
  Box(modifier.testTag(POSTER_WALL_TAG).clipToBounds().graphicsLayer { alpha = WALL_ALPHA }) {
    Canvas(Modifier.fillMaxSize()) { drawPlaceholderPosters(placeholderColors) }
    AsyncImage(
        model = imageUrl,
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
    )
  }
}

private fun DrawScope.drawPlaceholderPosters(colors: List<Color>) {
  val gap = Spacing.sm.toPx()
  val width = (size.width - gap * (COLUMNS - 1)) / COLUMNS
  val poster = Size(width, width * POSTER_HEIGHT_PER_WIDTH)
  val rowHeight = poster.height + gap
  val corner = CornerRadius(PosterCorner.toPx())
  repeat(COLUMNS) { column ->
    val x = column * (width + gap)
    val staggered = column % 2 == 1
    var y = if (staggered) -rowHeight / 2 else 0f
    var row = 0
    while (y < size.height) {
      drawRoundRect(colors[(row * 2 + column) % colors.size], Offset(x, y), poster, corner)
      y += rowHeight
      row++
    }
  }
}
