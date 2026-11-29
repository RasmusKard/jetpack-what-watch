package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text

/**
 * A disabled button cannot take focus, so the remote skips it. A [destructive] button, for an
 * action that throws choices away, is drawn in the theme's error colours.
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
  FocusButton(
      onClick,
      modifier.focusProperties { canFocus = enabled },
      enabled,
      if (destructive) ButtonLook.Destructive else ButtonLook.Action,
  ) {
    Text(text)
  }
}

@Composable
internal fun FilterValue(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
  FocusButton(onClick, modifier, look = ButtonLook.FilterValue, content = content)
}

private enum class ButtonLook {
  Action,
  Destructive,
  FilterValue,
}

@Composable
private fun FocusButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    look: ButtonLook = ButtonLook.Action,
    content: @Composable RowScope.() -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val shape = if (look == ButtonLook.FilterValue) MaterialTheme.shapes.small else CircleShape
  val destructive = look == ButtonLook.Destructive
  Button(
      onClick = onClick,
      modifier = modifier,
      enabled = enabled,
      scale = ButtonDefaults.scale(focusedScale = 1.05f),
      shape = ButtonDefaults.shape(shape),
      colors =
          ButtonDefaults.colors(
              containerColor = if (destructive) colors.errorContainer else colors.surfaceVariant,
              contentColor = if (destructive) colors.onErrorContainer else colors.onSurface,
              focusedContainerColor = if (destructive) colors.error else colors.primary,
              focusedContentColor = if (destructive) colors.onError else colors.onPrimary,
              disabledContainerColor = colors.surface,
              disabledContentColor = colors.onSurfaceVariant,
          ),
      border =
          ButtonDefaults.border(
              border =
                  Border(
                      BorderStroke(1.dp, if (destructive) colors.error else colors.border),
                      shape = shape,
                  ),
              focusedBorder = Border.None,
              disabledBorder = Border.None,
          ),
      content = content,
  )
}
