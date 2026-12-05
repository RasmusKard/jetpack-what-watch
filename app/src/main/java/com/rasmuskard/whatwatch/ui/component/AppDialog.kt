package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.ui.theme.Spacing

private const val SCRIM_ALPHA = 0.75f
private val TitleIconSize = 22.dp

class DialogOptions(
    val properties: DialogProperties =
        DialogProperties(usePlatformDefaultWidth = false, scrimAlpha = 0f),
    val contentSpacing: Dp = Spacing.md,
    val padding: PaddingValues = PaddingValues(Spacing.lg),
    val columnModifier: Modifier = Modifier,
    /** Keeps the dialog inside the TV safe area. Off for a dialog that places itself. */
    val keepToSafeArea: Boolean = true,
    /** Draws the filter's icon, in its colour, before the title. */
    val titleIcon: FilterIcon? = null,
)

/**
 * Calls [onClose] when back is pressed. [content] receives the [FocusRequester] for its first
 * control.
 */
@Composable
fun AppDialog(
    onClose: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    options: DialogOptions = DialogOptions(),
    content: @Composable ColumnScope.(initialFocus: FocusRequester) -> Unit,
) {
  AppDialog(onClose, { DialogTitle(title, options.titleIcon) }, modifier, options, content)
}

/** A dialog's [title], after [icon] in the filter's colour when there is one. */
@Composable
internal fun DialogTitle(title: String, icon: FilterIcon?, modifier: Modifier = Modifier) {
  Row(
      modifier,
      horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    icon?.let {
      Icon(
          painterResource(it.drawable),
          contentDescription = null,
          Modifier.size(TitleIconSize),
          tint = it.hue,
      )
    }
    Text(title, style = MaterialTheme.typography.headlineSmall)
  }
}

@Composable
fun AppDialog(
    onClose: () -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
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
            .then(
                if (options.keepToSafeArea) {
                  Modifier.padding(
                      horizontal = Spacing.safeAreaHorizontal,
                      vertical = Spacing.safeAreaVertical,
                  )
                } else {
                  Modifier
                },
            )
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
            Modifier.padding(options.padding).then(options.columnModifier),
            verticalArrangement = Arrangement.spacedBy(options.contentSpacing),
        ) {
          header()
          content(initialFocus)
        }
      }
    }
  }
}
