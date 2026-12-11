package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.ui.theme.AppTextStyles
import com.rasmuskard.whatwatch.ui.theme.ButtonShape
import com.rasmuskard.whatwatch.ui.theme.Spacing

private const val DISABLED_CONTAINER_ALPHA = 0.4f
private const val DISABLED_CONTENT_ALPHA = 0.5f

private val MainIconSize = 40.dp
private val IconSize = 22.dp
private val IconOnlySize = 40.dp
private val RoundSize = 48.dp
private val RoundIconSize = 24.dp
private val LargePadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm)
private val ContentPadding =
    PaddingValues(
        horizontal = Spacing.lg,
        vertical = ButtonDefaults.ContentPadding.calculateTopPadding(),
    )

enum class ButtonKind {
  Main,
  Outline,
  Destructive,
}

/**
 * A disabled button cannot take focus, so the remote skips it. [text] keeps to one line and ends in
 * an ellipsis when the button is given less than its width.
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    kind: ButtonKind = ButtonKind.Outline,
) {
  FocusButton(onClick.takeIf { enabled }, kind.look(), modifier, content = label(text, icon = null))
}

/** An [AppButton] with [icon] before [text]. */
@Composable
fun AppButton(
    text: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Outline,
) {
  FocusButton(onClick, kind.look(), modifier, content = label(text, icon))
}

/** An outline [AppButton] 40 dp square that shows only [icon], named by [contentDescription]. */
@Composable
fun IconOnlyButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  FocusButton(onClick, ButtonKind.Outline.look(PaddingValues()), modifier.size(IconOnlySize)) {
    Icon(painterResource(icon), contentDescription, Modifier.size(IconSize))
  }
}

/**
 * An outline button 48 dp round, as tall as [LargeButton], that shows only [icon], named by
 * [contentDescription]. The icon takes the button's content colour unless [tint] is given.
 */
@Composable
fun RoundIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
  FocusButton(
      onClick,
      ButtonKind.Outline.look(PaddingValues(), CircleShape),
      modifier.size(RoundSize),
  ) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Icon(
          painterResource(icon),
          contentDescription,
          Modifier.size(RoundIconSize),
          tint = tint ?: LocalContentColor.current,
      )
    }
  }
}

/** An [AppButton] 48 dp tall, with [icon] before [text]. */
@Composable
fun LargeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Outline,
    @DrawableRes icon: Int? = null,
) {
  FocusButton(onClick, kind.look(LargePadding), modifier, content = label(text, icon))
}

private fun label(text: String, @DrawableRes icon: Int?): @Composable RowScope.() -> Unit = {
  if (icon != null) {
    Icon(painterResource(icon), contentDescription = null, Modifier.size(IconSize))
    Spacer(Modifier.width(Spacing.xs))
  }
  Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/**
 * The screen's main action as a window: [icon] above [text], centred in the size it is given. Like
 * [AppButton], it cannot take focus while disabled.
 */
@Composable
fun MainActionButton(
    text: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
  val look = ButtonKind.Main.look(PaddingValues(), MaterialTheme.shapes.large)
  FocusButton(onClick.takeIf { enabled }, look, modifier.height(IntrinsicSize.Min)) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(painterResource(icon), contentDescription = null, Modifier.size(MainIconSize))
      Text(text, style = AppTextStyles.roll)
    }
  }
}

/**
 * A saved preset as an outline button. A preset [inEffect] holds the current filters and takes the
 * window look.
 */
@Composable
internal fun PresetButton(
    onClick: () -> Unit,
    inEffect: Boolean,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val look =
      if (inEffect) {
        val rest =
            RestLook(colors.secondaryContainer, colors.onSecondaryContainer, colors.secondary)
        ButtonLook(rest, ButtonShape, ContentPadding)
      } else {
        ButtonKind.Outline.look()
      }
  FocusButton(onClick, look, modifier, onLongClick, content)
}

@Composable
@ReadOnlyComposable
internal fun ButtonKind.look(
    padding: PaddingValues = ContentPadding,
    shape: Shape = ButtonShape,
): ButtonLook {
  val colors = MaterialTheme.colorScheme
  val rest =
      when (this) {
        ButtonKind.Main ->
            RestLook(colors.primaryContainer, colors.onPrimaryContainer, Color.Transparent)
        ButtonKind.Outline -> RestLook(Color.Transparent, colors.onBackground, colors.border)
        ButtonKind.Destructive -> RestLook(Color.Transparent, colors.error, colors.error)
      }
  return ButtonLook(rest, shape, padding)
}

internal class ButtonLook(val rest: RestLook, val shape: Shape, val padding: PaddingValues)

/** A null [onClick] disables the button: it takes the disabled look and cannot take focus. */
@Composable
internal fun FocusButton(
    onClick: (() -> Unit)?,
    look: ButtonLook,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
  val enabled = onClick != null
  val colors = MaterialTheme.colorScheme
  val interactionSource = remember { MutableInteractionSource() }
  val rest =
      if (enabled) look.rest
      else
          RestLook(
              container = colors.surface.copy(alpha = DISABLED_CONTAINER_ALPHA),
              content = colors.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA),
              outline = Color.Transparent,
          )
  // tv-material dims a disabled button's content further than the colours it is given, so the
  // button stays enabled for tv-material and draws the disabled look from these colours.
  Button(
      onClick = onClick ?: {},
      modifier =
          modifier
              .semantics { if (!enabled) disabled() }
              .focusProperties { canFocus = enabled }
              .then(focusRing(interactionSource, look.shape)),
      onLongClick = onLongClick.takeIf { enabled },
      scale = ButtonDefaults.scale(focusedScale = focusedScale()),
      shape = ButtonDefaults.shape(look.shape),
      colors =
          ButtonDefaults.colors(
              containerColor = rest.container,
              contentColor = rest.content,
              focusedContainerColor = rest.container,
              focusedContentColor = rest.content,
          ),
      border = ButtonDefaults.border(border = outline(rest.outline, look.shape)),
      contentPadding = look.padding,
      interactionSource = interactionSource,
      content = content,
  )
}
