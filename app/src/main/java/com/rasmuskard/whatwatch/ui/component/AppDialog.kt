package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import com.rasmuskard.whatwatch.ui.theme.Spacing

private const val SCRIM_ALPHA = 0.6f

/**
 * Shows [content] on a centered surface over the screen, and calls [onClose] when back is pressed.
 */
@Composable
fun AppDialog(
    onClose: () -> Unit,
    modifier: Modifier =
        Modifier.padding(
            horizontal = Spacing.safeAreaHorizontal,
            vertical = Spacing.safeAreaVertical,
        ),
    properties: DialogProperties =
        DialogProperties(usePlatformDefaultWidth = false, scrimAlpha = 0f),
    content: @Composable () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  Dialog(onDismissRequest = onClose, properties = properties) {
    Box(
        Modifier.fillMaxSize()
            .background(colors.scrim.copy(alpha = SCRIM_ALPHA))
            .onKeyEvent { event ->
              if (event.key != Key.Back) return@onKeyEvent false
              if (event.type == KeyEventType.KeyUp) onClose()
              true
            }
            .then(modifier),
        contentAlignment = Alignment.Center,
    ) {
      Surface(
          shape = MaterialTheme.shapes.extraLarge,
          colors =
              SurfaceDefaults.colors(
                  containerColor = colors.surface,
                  contentColor = colors.onSurface,
              ),
      ) {
        content()
      }
    }
  }
}
