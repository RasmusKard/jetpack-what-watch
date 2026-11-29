package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.ui.component.FilterIcon
import com.rasmuskard.whatwatch.ui.component.genreIcon
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val IconSize = 16.dp
private const val ROWS_PER_COLUMN = 9

private val SpecimenIcons: List<Pair<String, Int>> =
    FilterIcon.entries.map { it.name to it.drawable } +
        Genre.entries.map { it.apiName to genreIcon(it) }

@Composable
fun IconSpecimen(modifier: Modifier = Modifier) {
  ScreenFrame(modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
      SpecimenIcons.chunked(ROWS_PER_COLUMN).forEach { column ->
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
          column.forEach { (name, drawable) -> IconSample(name, drawable) }
        }
      }
    }
  }
}

@Composable
private fun IconSample(name: String, drawable: Int) {
  Row(
      horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
        painterResource(drawable),
        contentDescription = null,
        modifier = Modifier.size(IconSize).testTag("icon:$name"),
    )
    Text(name, style = MaterialTheme.typography.bodyMedium)
  }
}
