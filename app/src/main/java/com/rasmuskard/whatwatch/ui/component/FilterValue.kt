package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface

/**
 * The control a filter shows at rest: one focus stop that holds the filter's current value as
 * [content]. It adds no padding.
 */
@Composable
internal fun FilterValue(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val shape = MaterialTheme.shapes.small
  Surface(
      onClick = onClick,
      modifier = modifier,
      shape = ClickableSurfaceDefaults.shape(shape),
      colors =
          ClickableSurfaceDefaults.colors(
              containerColor = colors.surfaceVariant,
              contentColor = colors.onSurface,
              focusedContainerColor = colors.primary,
              focusedContentColor = colors.onPrimary,
              pressedContainerColor = colors.primary,
              pressedContentColor = colors.onPrimary,
          ),
      scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
      border =
          ClickableSurfaceDefaults.border(
              border = Border(BorderStroke(1.dp, colors.border), shape = shape),
              focusedBorder = Border.None,
              pressedBorder = Border.None,
          ),
      content = content,
  )
}
