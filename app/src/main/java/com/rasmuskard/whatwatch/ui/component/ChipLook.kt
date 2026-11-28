package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.FilterChipDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R

/** What a chip shows without focus. With focus, every look turns `primary` and keeps its mark. */
internal enum class ChipLook(@DrawableRes val mark: Int, val textDecoration: TextDecoration?) {
  Off(R.drawable.chip_mark_off, null),
  Checked(R.drawable.chip_mark_check, null),
  Crossed(R.drawable.chip_mark_cross, TextDecoration.LineThrough),
}

internal data class ChipLookColors(val container: Color, val content: Color, val border: Color)

@Composable
@ReadOnlyComposable
internal fun ChipLook.colors(): ChipLookColors {
  val colors = MaterialTheme.colorScheme
  return when (this) {
    ChipLook.Off -> ChipLookColors(Color.Transparent, colors.onSurfaceVariant, colors.border)
    ChipLook.Checked ->
        ChipLookColors(colors.secondaryContainer, colors.onSecondaryContainer, colors.secondary)
    ChipLook.Crossed ->
        ChipLookColors(colors.tertiaryContainer, colors.onTertiaryContainer, colors.tertiary)
  }
}

/** The look's mark in the current content colour. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ChipMark(look: ChipLook, modifier: Modifier = Modifier) {
  Icon(
      painterResource(look.mark),
      contentDescription = null,
      modifier = modifier.size(FilterChipDefaults.IconSize),
  )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun MarkedChip(
    text: String,
    look: ChipLook,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val shape = MaterialTheme.shapes.small
  val (container, content, outline) = look.colors()
  val focus = MaterialTheme.colorScheme.primary
  val onFocus = MaterialTheme.colorScheme.onPrimary
  val border = Border(BorderStroke(1.dp, outline), shape = shape)
  // FilterChip picks its colours by `selected`; a look's colours hold whether selected or not.
  FilterChip(
      selected = look != ChipLook.Off,
      onClick = onClick,
      modifier = modifier,
      leadingIcon = { ChipMark(look) },
      shape = FilterChipDefaults.shape(shape),
      colors =
          FilterChipDefaults.colors(
              containerColor = container,
              contentColor = content,
              focusedContainerColor = focus,
              focusedContentColor = onFocus,
              pressedContainerColor = focus,
              pressedContentColor = onFocus,
              selectedContainerColor = container,
              selectedContentColor = content,
              focusedSelectedContainerColor = focus,
              focusedSelectedContentColor = onFocus,
              pressedSelectedContainerColor = focus,
              pressedSelectedContentColor = onFocus,
          ),
      scale = FilterChipDefaults.scale(focusedScale = 1.05f),
      border =
          FilterChipDefaults.border(
              border = border,
              focusedBorder = Border.None,
              selectedBorder = border,
              focusedSelectedBorder = Border.None,
          ),
  ) {
    Text(text, style = MaterialTheme.typography.labelMedium, textDecoration = look.textDecoration)
  }
}
