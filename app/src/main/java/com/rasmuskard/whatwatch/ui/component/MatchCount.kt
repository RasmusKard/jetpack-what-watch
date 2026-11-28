package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.StringRes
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

/** How many titles match the filters, or why that is not known. */
sealed interface MatchCount {
  data object Counting : MatchCount

  data class Counted(val titles: Int) : MatchCount

  data class Failed(val error: ApiError) : MatchCount
}

/**
 * Says in one line how many titles match the filters, or that the count is still running or
 * unknown. It cannot be focused. A screen reader announces each change politely.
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
      is MatchCount.Failed -> stringResource(error.unknownCount)
    }

private val ApiError.unknownCount: Int
  @StringRes
  get() =
      when (this) {
        ApiError.Unreachable -> R.string.match_count_unreachable
        ApiError.RateLimited -> R.string.match_count_rate_limited
        ApiError.Unexpected -> R.string.match_count_unexpected
      }
