package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.FilterChipDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ToggleChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val shape = MaterialTheme.shapes.small
  FilterChip(
      selected = selected,
      onClick = onClick,
      modifier = modifier,
      leadingIcon = {
        Icon(
            painterResource(
                if (selected) R.drawable.toggle_chip_on else R.drawable.toggle_chip_off,
            ),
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
              selectedContainerColor = colors.secondaryContainer,
              selectedContentColor = colors.onSecondaryContainer,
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
              selectedBorder = Border(BorderStroke(1.dp, colors.secondary), shape = shape),
              focusedSelectedBorder = Border.None,
          ),
  ) {
    Text(text, style = MaterialTheme.typography.labelMedium)
  }
}
