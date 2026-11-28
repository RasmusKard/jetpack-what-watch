package com.rasmuskard.whatwatch.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.ui.theme.Spacing

/**
 * A full-screen, centered message for loading and error states. Screen readers announce [text]
 * politely whenever it appears or changes.
 */
@Composable
fun StatusMessage(
    text: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit = {},
) {
  Column(
      modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(Spacing.lg, Alignment.CenterVertically),
      horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(text, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    content()
  }
}
