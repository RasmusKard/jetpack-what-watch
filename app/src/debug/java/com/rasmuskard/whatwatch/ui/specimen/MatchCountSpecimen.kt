package com.rasmuskard.whatwatch.ui.specimen

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.ui.component.MatchCount
import com.rasmuskard.whatwatch.ui.component.MatchCountText
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing

private const val MANY_TITLES = 65_387

private val Samples =
    listOf(
        R.string.specimen_match_counting to MatchCount.Counting,
        R.string.specimen_match_many to MatchCount.Counted(MANY_TITLES),
        R.string.specimen_match_one to MatchCount.Counted(1),
        R.string.specimen_match_none to MatchCount.Counted(0),
        R.string.specimen_match_unreachable to MatchCount.Failed(ApiError.Unreachable),
        R.string.specimen_match_rate_limited to MatchCount.Failed(ApiError.RateLimited),
        R.string.specimen_match_unexpected to MatchCount.Failed(ApiError.Unexpected),
    )

@Composable
fun MatchCountSpecimen(modifier: Modifier = Modifier) {
  ScreenFrame(modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
      Samples.forEach { (caption, count) -> MatchCountSample(caption, count) }
    }
  }
}

@Composable
private fun MatchCountSample(@StringRes caption: Int, count: MatchCount) {
  Column {
    Text(
        stringResource(caption),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    MatchCountText(count)
  }
}
