package com.rasmuskard.whatwatch.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.tv.material3.Text

/**
 * A full-screen, centered message for loading and error states. Screen readers announce [text]
 * politely whenever it appears or changes.
 */
@Composable
fun StatusMessage(text: String, modifier: Modifier = Modifier) {
  Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize()) {
    Text(text, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
  }
}
