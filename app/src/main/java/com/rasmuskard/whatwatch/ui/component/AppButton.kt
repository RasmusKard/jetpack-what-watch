package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text

/** A pill-shaped action. A disabled button cannot take focus, so the remote skips it. */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
  val colors = MaterialTheme.colorScheme
  Button(
      onClick = onClick,
      modifier = modifier.focusProperties { canFocus = enabled },
      enabled = enabled,
      scale = ButtonDefaults.scale(focusedScale = 1.05f),
      colors =
          ButtonDefaults.colors(
              containerColor = colors.surfaceVariant,
              contentColor = colors.onSurface,
              focusedContainerColor = colors.primary,
              focusedContentColor = colors.onPrimary,
              disabledContainerColor = colors.surface,
              disabledContentColor = colors.onSurfaceVariant,
          ),
      border =
          ButtonDefaults.border(
              border = Border(BorderStroke(1.dp, colors.border)),
              focusedBorder = Border.None,
              disabledBorder = Border.None,
          ),
  ) {
    Text(text)
  }
}
