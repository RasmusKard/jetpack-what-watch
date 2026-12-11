package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.IconOnlyButton

@Composable
internal fun SettingsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
  IconOnlyButton(R.drawable.ic_settings, stringResource(R.string.settings), onClick, modifier)
}
