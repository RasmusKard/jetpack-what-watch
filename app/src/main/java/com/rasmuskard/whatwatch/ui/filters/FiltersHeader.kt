package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.theme.AppTextStyles
import com.rasmuskard.whatwatch.ui.theme.Spacing
import com.rasmuskard.whatwatch.update.AvailableUpdate
import com.rasmuskard.whatwatch.update.InstallState

private val HeaderHeight = 40.dp

/** The die and wordmark, and on the right the update button while a newer release is out. */
@Composable
internal fun FiltersHeader(
    update: AvailableUpdate?,
    updateFocus: FocusRequester,
    onUpdate: () -> Unit,
) {
  Row(
      Modifier.fillMaxWidth().height(HeaderHeight),
      horizontalArrangement = Arrangement.spacedBy(Spacing.md),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
        Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      Image(painterResource(R.drawable.ic_die_mark), contentDescription = null)
      Text(stringResource(R.string.app_name), style = AppTextStyles.wordmark)
    }
    update?.let { UpdateButton(it, updateFocus, onUpdate) }
    LanguageToggle(Modifier.wrapContentHeight(unbounded = true))
  }
}

/** Today's update button, and the line that says an install failed, to its left. */
@Composable
private fun RowScope.UpdateButton(
    update: AvailableUpdate,
    focus: FocusRequester,
    onClick: () -> Unit,
) {
  val installing = update.install == InstallState.InProgress
  var pressed by remember { mutableStateOf(false) }
  LaunchedEffect(installing) {
    if (pressed && !installing) focus.requestFocus()
  }
  if (update.install == InstallState.Failed) {
    Text(
        stringResource(R.string.filters_update_failed),
        modifier =
            Modifier.weight(1f, fill = false).semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
  }
  AppButton(
      if (installing) stringResource(R.string.filters_updating)
      else stringResource(R.string.filters_update, update.release.version.toString()),
      onClick = {
        pressed = true
        onClick()
      },
      modifier = Modifier.wrapContentHeight(unbounded = true).focusRequester(focus),
      enabled = !installing,
  )
}
