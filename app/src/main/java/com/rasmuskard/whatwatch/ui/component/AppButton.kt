package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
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
      onClick.takeIf { enabled },
      modifier,
      if (destructive) ButtonLook.Destructive else ButtonLook.Action,
  ) {
    Text(text)
  }
}

/**
 * Fills the width it is given, with [icon] and [text] centred. Like [AppButton], it cannot take
 * focus while disabled.
 */
@Composable
fun MainActionButton(
    text: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
  FocusButton(onClick.takeIf { enabled }, modifier, ButtonLook.Main) {
    Spacer(Modifier.weight(1f))
    Icon(painterResource(icon), contentDescription = null, Modifier.size(MainIconSize))
    Spacer(Modifier.width(Spacing.xs))
    Text(text, style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.weight(1f))
  }
}

/**
 * A filter's value as one focus stop. A value [inEffect] narrows the roll and looks like a checked
 * chip; any other value, such as "Any", looks like a chip that is off. Holding OK calls
 * [onLongClick] in place of [onClick].
 */
@Composable
internal fun FilterValue(
    onClick: () -> Unit,
    inEffect: Boolean,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
  val look = if (inEffect) ButtonLook.FilterInEffect else ButtonLook.FilterAny
  FocusButton(onClick, modifier, look, onLongClick, content)
}

private enum class ButtonLook {
  Action,
  Destructive,
  FilterAny,
  FilterInEffect,
  Main,
}

/** A null [onClick] disables the button: it takes the disabled look and cannot take focus. */
@Composable
private fun FocusButton(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    look: ButtonLook = ButtonLook.Action,
    onLongClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
  val enabled = onClick != null
  val colors = MaterialTheme.colorScheme
  val destructive = look == ButtonLook.Destructive
  val (restContainer, restContent, restOutline) =
      when (look) {
        ButtonLook.Destructive ->
            ChipLookColors(colors.errorContainer, colors.onErrorContainer, colors.error)
        ButtonLook.Main ->
            ChipLookColors(colors.primaryContainer, colors.onPrimaryContainer, colors.border)
        ButtonLook.Action -> ChipLookColors(colors.surfaceVariant, colors.onSurface, colors.border)
        ButtonLook.FilterAny -> ChipLook.Off.colors()
        ButtonLook.FilterInEffect -> ChipLook.Checked.colors()
      }
  val shape =
      if (look == ButtonLook.FilterAny || look == ButtonLook.FilterInEffect) {
        MaterialTheme.shapes.small
      } else {
        CircleShape
      }
  Button(
      onClick = onClick ?: {},
      modifier = modifier.focusProperties { canFocus = enabled },
      onLongClick = onLongClick,
      enabled = enabled,
      scale = ButtonDefaults.scale(focusedScale = FOCUSED_SCALE),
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
              border = restBorder(restOutline, shape),
              focusedBorder = Border.None,
              disabledBorder = Border.None,
          ),
      contentPadding =
          if (look == ButtonLook.Main) MainContentPadding else ButtonDefaults.ContentPadding,
      content = content,
  )
}
