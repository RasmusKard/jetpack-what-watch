package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.ui.theme.Spacing

private const val SCRIM_ALPHA = 0.6f

/**
 * The optional presentation of an [AppDialog]: its window [properties], the [contentSpacing]
 * between the heading and each control, and a [contentModifier] for the column, such as a scroll.
 */
class DialogOptions(
    val properties: DialogProperties =
        DialogProperties(usePlatformDefaultWidth = false, scrimAlpha = 0f),
    val contentSpacing: Dp = Spacing.md,
    val contentModifier: Modifier = Modifier,
)

/**
 * Shows [content] on a centered surface over the screen, below a [title] heading, and calls
 * [onClose] when back is pressed. [content] receives the [FocusRequester] to attach to its first
 * control, which takes focus when the dialog opens. [options] sets the window, spacing and column
 * modifier.
 */
@Composable
fun AppDialog(
    onClose: () -> Unit,
    title: String,
    modifier: Modifier =
        Modifier.padding(
            horizontal = Spacing.safeAreaHorizontal,
            vertical = Spacing.safeAreaVertical,
        ),
    options: DialogOptions = DialogOptions(),
    content: @Composable ColumnScope.(initialFocus: FocusRequester) -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  Dialog(onDismissRequest = onClose, properties = options.properties) {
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
        val initialFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) { initialFocus.requestFocus() }
        Column(
            Modifier.padding(Spacing.lg).then(options.contentModifier),
            verticalArrangement = Arrangement.spacedBy(options.contentSpacing),
        ) {
          Text(title, style = MaterialTheme.typography.headlineSmall)
          content(initialFocus)
        }
      }
    }
  }
}
