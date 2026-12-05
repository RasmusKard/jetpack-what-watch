package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.FilterChipDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.theme.Spacing

internal enum class ChipLook(@DrawableRes val mark: Int, val textDecoration: TextDecoration?) {
  Off(R.drawable.chip_mark_off, null),
  Checked(R.drawable.chip_mark_check, null),
  Crossed(R.drawable.chip_mark_cross, TextDecoration.LineThrough),
}

@Composable
@ReadOnlyComposable
internal fun ChipLook.colors(): RestLook {
  val colors = MaterialTheme.colorScheme
  return when (this) {
    ChipLook.Off -> RestLook(Color.Transparent, colors.onSurfaceVariant, colors.border)
    ChipLook.Checked ->
        RestLook(colors.secondaryContainer, colors.onSecondaryContainer, colors.secondary)
    ChipLook.Crossed ->
        RestLook(colors.tertiaryContainer, colors.onTertiaryContainer, colors.tertiary)
  }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun MarkedChip(
    text: String,
    look: ChipLook,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
) {
  val shape = MaterialTheme.shapes.small
  val rest = look.colors()
  val border = outline(rest.outline, shape)
  val interactionSource = remember { MutableInteractionSource() }
  FilterChip(
      selected = look != ChipLook.Off,
      onClick = onClick,
      modifier = modifier.then(focusRing(interactionSource, shape)),
      leadingIcon = { Mark(look) },
      shape = FilterChipDefaults.shape(shape),
      colors =
          FilterChipDefaults.colors(
              containerColor = rest.container,
              contentColor = rest.content,
              focusedContainerColor = rest.container,
              focusedContentColor = rest.content,
              pressedContainerColor = rest.container,
              pressedContentColor = rest.content,
              selectedContainerColor = rest.container,
              selectedContentColor = rest.content,
              focusedSelectedContainerColor = rest.container,
              focusedSelectedContentColor = rest.content,
              pressedSelectedContainerColor = rest.container,
              pressedSelectedContentColor = rest.content,
          ),
      scale = FilterChipDefaults.scale(focusedScale = focusedScale()),
      border =
          FilterChipDefaults.border(
              border = border,
              focusedBorder = border,
              selectedBorder = border,
              focusedSelectedBorder = border,
          ),
      interactionSource = interactionSource,
  ) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      if (icon != null) ValueIcon(icon)
      Text(text, style = MaterialTheme.typography.labelMedium, textDecoration = look.textDecoration)
    }
  }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun Mark(look: ChipLook) {
  Icon(
      painterResource(look.mark),
      contentDescription = null,
      Modifier.size(FilterChipDefaults.IconSize),
  )
}
