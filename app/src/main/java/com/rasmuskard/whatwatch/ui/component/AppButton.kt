package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.ui.theme.ButtonShape
import com.rasmuskard.whatwatch.ui.theme.Spacing

private const val DISABLED_CONTAINER_ALPHA = 0.4f
private const val DISABLED_CONTENT_ALPHA = 0.5f

private val MainIconSize = 28.dp
private val MainContentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm)

/** The three looks of a button with a text label. */
enum class ButtonKind {
  /** The screen's main action, such as Roll again or Done. */
  Main,
  Outline,
  /** An action that throws choices away. */
  Destructive,
}

/** A disabled button cannot take focus, so the remote skips it. */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    kind: ButtonKind = ButtonKind.Outline,
) {
  FocusButton(onClick.takeIf { enabled }, kind.look(), modifier) { Text(text) }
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
  FocusButton(onClick.takeIf { enabled }, ButtonKind.Main.look(MainContentPadding), modifier) {
    Spacer(Modifier.weight(1f))
    Icon(painterResource(icon), contentDescription = null, Modifier.size(MainIconSize))
    Spacer(Modifier.width(Spacing.xs))
    Text(text, style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.weight(1f))
  }
}

/**
 * A filter's value as one focus stop. A value [inEffect] narrows the roll and looks like a checked
 * chip; any other value, such as "Any", looks like a chip that is off.
 */
@Composable
internal fun FilterValue(
    onClick: () -> Unit,
    inEffect: Boolean,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
  val rest = (if (inEffect) ChipLook.Checked else ChipLook.Off).colors()
  val look = ButtonLook(rest, MaterialTheme.shapes.small, ButtonDefaults.ContentPadding)
  FocusButton(onClick, look, modifier, onLongClick, content)
}

@Composable
@ReadOnlyComposable
private fun ButtonKind.look(padding: PaddingValues = ButtonDefaults.ContentPadding): ButtonLook {
  val colors = MaterialTheme.colorScheme
  val rest =
      when (this) {
        ButtonKind.Main ->
            RestLook(colors.primaryContainer, colors.onPrimaryContainer, Color.Transparent)
        ButtonKind.Outline -> RestLook(Color.Transparent, colors.onBackground, colors.border)
        ButtonKind.Destructive -> RestLook(Color.Transparent, colors.error, colors.error)
      }
  return ButtonLook(rest, ButtonShape, padding)
}

private class ButtonLook(val rest: RestLook, val shape: Shape, val padding: PaddingValues)

/** A null [onClick] disables the button: it takes the disabled look and cannot take focus. */
@Composable
private fun FocusButton(
    onClick: (() -> Unit)?,
    look: ButtonLook,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
  val enabled = onClick != null
  val colors = MaterialTheme.colorScheme
  val interactionSource = remember { MutableInteractionSource() }
  val rest = look.rest
  Button(
      onClick = onClick ?: {},
      modifier =
          modifier
              .focusProperties { canFocus = enabled }
              .then(focusRing(interactionSource, look.shape)),
      onLongClick = onLongClick,
      enabled = enabled,
      scale = ButtonDefaults.scale(focusedScale = FOCUSED_SCALE),
      shape = ButtonDefaults.shape(look.shape),
      colors =
          ButtonDefaults.colors(
              containerColor = rest.container,
              contentColor = rest.content,
              focusedContainerColor = rest.container,
              focusedContentColor = rest.content,
              disabledContainerColor = colors.surface.copy(alpha = DISABLED_CONTAINER_ALPHA),
              disabledContentColor = colors.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA),
          ),
      border =
          ButtonDefaults.border(
              border = outline(rest.outline, look.shape),
              disabledBorder = Border.None,
              focusedDisabledBorder = Border.None,
          ),
      contentPadding = look.padding,
      interactionSource = interactionSource,
      content = content,
  )
}
