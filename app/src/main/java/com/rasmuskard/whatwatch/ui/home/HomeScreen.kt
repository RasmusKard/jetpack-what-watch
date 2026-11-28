package com.rasmuskard.whatwatch.ui.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.tv.material3.Surface
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.StatusMessage
import com.rasmuskard.whatwatch.ui.theme.AppTheme

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
  Surface(modifier = modifier.fillMaxSize()) { StatusMessage(stringResource(R.string.app_name)) }
}

@Preview(device = Devices.TV_1080p)
@Composable
internal fun HomeScreenPreview() {
  AppTheme { HomeScreen() }
}
