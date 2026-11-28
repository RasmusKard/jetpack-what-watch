package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text

/** A disabled button cannot take focus, so the remote skips it. */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
  FocusButton(onClick, modifier.focusProperties { canFocus = enabled }, enabled) { Text(text) }
}

/**
 * The control a filter shows at rest: one focus stop that holds the filter's current value as
 * [content], laid out in a row. It adds no padding.
 */
@Composable
internal fun FilterValue(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
  FocusButton(
      onClick,
      modifier,
      shape = MaterialTheme.shapes.small,
      contentPadding = PaddingValues(),
      content = content,
  )
}

@Composable
private fun FocusButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  Button(
      onClick = onClick,
      modifier = modifier,
      enabled = enabled,
      scale = ButtonDefaults.scale(focusedScale = 1.05f),
      shape = ButtonDefaults.shape(shape),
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
              border = Border(BorderStroke(1.dp, colors.border), shape = shape),
              focusedBorder = Border.None,
              disabledBorder = Border.None,
          ),
      contentPadding = contentPadding,
      content = content,
  )
}
