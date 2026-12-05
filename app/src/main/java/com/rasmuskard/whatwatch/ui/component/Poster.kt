package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import coil3.compose.AsyncImage
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.theme.Spacing

private const val POSTER_ASPECT_RATIO = 2f / 3f
private val LogoHeight = 12.dp
private val PlaceholderIconSize = 64.dp
private val DashWidth = 2.dp
private val DashLength = 4.dp
private val DashGap = 2.dp

/**
 * A title's poster at a 2:3 ratio, with TMDB's logo below it as the poster's source.
 *
 * Give it a width: the poster fills that width. While [posterUrl] is null, loading or failed, a
 * placeholder of the same size stands in for the image.
 */
@Composable
fun Poster(posterUrl: String?, contentDescription: String, modifier: Modifier = Modifier) {
  val placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceVariant)
  Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
    AsyncImage(
        model = posterUrl,
        contentDescription = contentDescription,
        modifier =
            Modifier.fillMaxWidth()
                .aspectRatio(POSTER_ASPECT_RATIO)
                .clip(MaterialTheme.shapes.medium),
        placeholder = placeholder,
        error = placeholder,
        contentScale = ContentScale.Crop,
    )
    Image(
        painterResource(R.drawable.tmdb_logo),
        contentDescription = stringResource(R.string.poster_from_tmdb),
        modifier = Modifier.height(LogoHeight),
    )
  }
}

/**
 * Stands where a poster goes while there is none to show: [icon] centred in a poster-sized slot, on
 * a window fill, or inside a dashed outline when [dashed].
 */
@Composable
fun PosterSlot(@DrawableRes icon: Int, dashed: Boolean, modifier: Modifier = Modifier) {
  val colors = MaterialTheme.colorScheme
  val shape = MaterialTheme.shapes.medium
  val look =
      if (dashed) {
        Modifier.drawBehind {
          val width = DashWidth.toPx()
          val dashes = floatArrayOf(DashLength.toPx(), DashGap.toPx())
          val inside = shape.createOutline(size, layoutDirection, this)
          drawOutline(
              inside,
              colors.borderVariant,
              style = Stroke(width * 2, pathEffect = PathEffect.dashPathEffect(dashes)),
          )
        }
      } else {
        Modifier.background(colors.surfaceVariant, shape)
      }
  Box(
      modifier.fillMaxWidth().aspectRatio(POSTER_ASPECT_RATIO).clip(shape).then(look),
      contentAlignment = Alignment.Center,
  ) {
    Icon(
        painterResource(icon),
        contentDescription = null,
        modifier = Modifier.size(PlaceholderIconSize),
        tint = colors.onSurfaceVariant,
    )
  }
}
