package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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
internal enum class ChipLook(@DrawableRes val mark: Int) {
  Off(R.drawable.chip_mark_off),
  Checked(R.drawable.chip_mark_check),
  Crossed(R.drawable.chip_mark_cross),
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun MarkedChip(
    text: String,
    look: ChipLook,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val shape = MaterialTheme.shapes.small
  val crossed = look == ChipLook.Crossed
  FilterChip(
      selected = look != ChipLook.Off,
      onClick = onClick,
      modifier = modifier,
      leadingIcon = {
        Icon(
            painterResource(look.mark),
            contentDescription = null,
            modifier = Modifier.size(FilterChipDefaults.IconSize),
        )
      },
      shape = FilterChipDefaults.shape(shape),
      colors =
          FilterChipDefaults.colors(
              containerColor = Color.Transparent,
              contentColor = colors.onSurfaceVariant,
              focusedContainerColor = colors.primary,
              focusedContentColor = colors.onPrimary,
              pressedContainerColor = colors.primary,
              pressedContentColor = colors.onPrimary,
              selectedContainerColor =
                  if (crossed) colors.tertiaryContainer else colors.secondaryContainer,
              selectedContentColor =
                  if (crossed) colors.onTertiaryContainer else colors.onSecondaryContainer,
              focusedSelectedContainerColor = colors.primary,
              focusedSelectedContentColor = colors.onPrimary,
              pressedSelectedContainerColor = colors.primary,
              pressedSelectedContentColor = colors.onPrimary,
          ),
      scale = FilterChipDefaults.scale(focusedScale = 1.05f),
      border =
          FilterChipDefaults.border(
              border = Border(BorderStroke(1.dp, colors.border), shape = shape),
              focusedBorder = Border.None,
              selectedBorder =
                  Border(
                      BorderStroke(1.dp, if (crossed) colors.tertiary else colors.secondary),
                      shape = shape,
                  ),
              focusedSelectedBorder = Border.None,
          ),
  ) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        textDecoration = if (crossed) TextDecoration.LineThrough else null,
    )
  }
}
