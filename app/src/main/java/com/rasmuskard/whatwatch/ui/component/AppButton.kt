package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.ui.theme.Spacing

private const val DISABLED_CONTAINER_ALPHA = 0.4f
private const val DISABLED_CONTENT_ALPHA = 0.5f

private val MainIconSize = 28.dp
private val MainContentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm)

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

/** Fills the width it is given, with [icon] and [text] centred. */
@Composable
fun MainActionButton(
    text: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  FocusButton(onClick, modifier, look = ButtonLook.Main) {
    Spacer(Modifier.weight(1f))
    Icon(painterResource(icon), contentDescription = null, Modifier.size(MainIconSize))
    Spacer(Modifier.width(Spacing.xs))
    Text(text, style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.weight(1f))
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
  Main,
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
  val (restContainer, restContent) =
      when (look) {
        ButtonLook.Destructive -> colors.errorContainer to colors.onErrorContainer
        ButtonLook.Main -> colors.primaryContainer to colors.onPrimaryContainer
        ButtonLook.Action,
        ButtonLook.FilterValue -> colors.surfaceVariant to colors.onSurface
      }
  Button(
      onClick = onClick,
      modifier = modifier,
      enabled = enabled,
      scale = ButtonDefaults.scale(focusedScale = 1.05f),
      shape = ButtonDefaults.shape(shape),
      colors =
          ButtonDefaults.colors(
              containerColor = restContainer,
              contentColor = restContent,
              focusedContainerColor = if (destructive) colors.error else colors.primary,
              focusedContentColor = if (destructive) colors.onError else colors.onPrimary,
              disabledContainerColor = colors.surfaceVariant.copy(alpha = DISABLED_CONTAINER_ALPHA),
              disabledContentColor = colors.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA),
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
      contentPadding =
          if (look == ButtonLook.Main) MainContentPadding else ButtonDefaults.ContentPadding,
      content = content,
  )
}
