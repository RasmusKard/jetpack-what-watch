package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.theme.Spacing

private const val POSTER_ASPECT_RATIO = 2f / 3f
private val LogoHeight = 12.dp

/**
 * A title's poster at a 2:3 ratio, with TMDB's logo and notice below it.
 *
 * Give it a width: the poster fills that width and the attribution wraps to it. While [posterUrl]
 * is null, loading or failed, a placeholder of the same size stands in for the image.
 */
@Composable
fun Poster(posterUrl: String?, contentDescription: String, modifier: Modifier = Modifier) {
  val placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceVariant)
  Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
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
    Column(
        Modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
      Image(
          painterResource(R.drawable.tmdb_logo),
          contentDescription = stringResource(R.string.tmdb_logo),
          modifier = Modifier.height(LogoHeight),
      )
      Text(
          stringResource(R.string.tmdb_notice),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          style = MaterialTheme.typography.bodySmall,
      )
    }
  }
}
