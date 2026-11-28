package com.rasmuskard.whatwatch.ui.theme

import androidx.compose.runtime.Composable
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

@Composable
fun AppTheme(content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = darkColorScheme(), content = content)
}
