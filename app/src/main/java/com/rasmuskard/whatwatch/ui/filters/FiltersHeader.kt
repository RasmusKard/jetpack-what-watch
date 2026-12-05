package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.foundation.Image
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.theme.AppTextStyles
import com.rasmuskard.whatwatch.ui.theme.Spacing
import com.rasmuskard.whatwatch.update.AvailableUpdate
import com.rasmuskard.whatwatch.update.InstallState

private val HeaderHeight = 40.dp

/**
 * The logo, and the update button that opens What's new, and the language toggle. Left from the
 * first button stays in the header.
 */
@Composable
internal fun FiltersHeader(
    update: AvailableUpdate?,
    updateFocus: FocusRequester,
    onInstallUpdate: () -> Unit,
) {
  var whatsNewOpen by rememberSaveable { mutableStateOf(false) }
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
    Row(
        Modifier.focusProperties {
              onExit = {
                if (requestedFocusDirection == FocusDirection.Left) cancelFocusChange()
              }
            }
            .focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      val buttonHeight = Modifier.wrapContentHeight(unbounded = true)
      update?.let {
        UpdateButton(it, { whatsNewOpen = true }, buttonHeight.focusRequester(updateFocus))
      }
      LanguageToggle(buttonHeight)
    }
  }
  if (whatsNewOpen && update != null) {
    WhatsNewDialog(update, onInstallUpdate, onClose = { whatsNewOpen = false })
  }
}

/** Reads "Updating…" and is disabled while the update downloads. */
@Composable
private fun UpdateButton(
    update: AvailableUpdate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  if (update.install == InstallState.InProgress) {
    AppButton(stringResource(R.string.filters_updating), onClick, modifier, enabled = false)
  } else {
    AppButton(
        stringResource(R.string.filters_update, update.release.latest.version.toString()),
        R.drawable.ic_download,
        onClick,
        modifier,
    )
  }
}
