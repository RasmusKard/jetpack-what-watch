package com.rasmuskard.whatwatch.ui.theme

import androidx.compose.runtime.Composable
import androidx.tv.material3.MaterialTheme

@Composable
fun AppTheme(content: @Composable () -> Unit) {
  MaterialTheme(
      colorScheme = AppColorScheme,
      shapes = AppShapes,
      typography = AppTypography,
      content = content,
  )
}
