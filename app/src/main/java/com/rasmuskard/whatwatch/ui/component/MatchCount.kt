package com.rasmuskard.whatwatch.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.ui.problem

sealed interface MatchCount {
  data object Counting : MatchCount

  data class Counted(val titles: Int) : MatchCount

  data class Failed(val error: ApiError) : MatchCount
}

/**
 * One line, cut with an ellipsis when it does not fit. It cannot be focused. A screen reader
 * announces each change politely.
 */
@Composable
fun MatchCountText(count: MatchCount, modifier: Modifier = Modifier) {
  Text(
      count.text(),
      style = MaterialTheme.typography.bodyMedium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
  )
}

@Composable
private fun MatchCount.text(): String =
    when (this) {
      MatchCount.Counting -> stringResource(R.string.match_count_counting)
      is MatchCount.Counted ->
          if (titles == 0) {
            stringResource(R.string.match_count_none)
          } else {
            pluralStringResource(R.plurals.match_count_titles, titles, titles)
          }
      is MatchCount.Failed ->
          stringResource(R.string.match_count_unknown, stringResource(error.problem))
    }
