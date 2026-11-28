package com.rasmuskard.whatwatch.ui.specimen

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.Poster
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val PosterWidth = 200.dp

@Composable
fun PosterSpecimen(modifier: Modifier = Modifier) {
  ScreenFrame(modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xl)) {
      PosterSample(R.string.specimen_poster_loaded, "file:///android_asset/sample_poster.jpg")
      PosterSample(R.string.specimen_poster_missing, posterUrl = null)
      PosterSample(R.string.specimen_poster_failed, "file:///android_asset/missing_poster.jpg")
    }
  }
}

@Composable
private fun PosterSample(@StringRes caption: Int, posterUrl: String?) {
  val captionText = stringResource(caption)
  Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
    Text(captionText, style = MaterialTheme.typography.titleMedium)
    Poster(
        posterUrl,
        stringResource(R.string.specimen_poster_description, captionText),
        Modifier.width(PosterWidth),
    )
  }
}
