package com.rasmuskard.whatwatch.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults

/**
 * Fills the screen with the theme background and keeps [content] inside the TV safe area.
 * [backdrop] draws behind [content] across the whole screen, safe area included.
 */
@Composable
fun ScreenFrame(
    modifier: Modifier = Modifier,
    backdrop: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
  Surface(
      modifier = modifier.fillMaxSize(),
      colors =
          SurfaceDefaults.colors(
              containerColor = MaterialTheme.colorScheme.background,
              contentColor = MaterialTheme.colorScheme.onBackground,
          ),
  ) {
    Box(Modifier.fillMaxSize(), content = backdrop)
    Box(
        modifier =
            Modifier.fillMaxSize()
                .padding(
                    horizontal = Spacing.safeAreaHorizontal,
                    vertical = Spacing.safeAreaVertical,
                ),
        content = content,
    )
  }
}
