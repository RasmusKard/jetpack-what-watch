package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.ui.theme.AppShapes
import com.rasmuskard.whatwatch.ui.theme.Spacing

private const val SCRIM_ALPHA = 0.75f
private val TitleIconSize = 22.dp

class DialogOptions(
    val contentSpacing: Dp = Spacing.md,
    val padding: PaddingValues = PaddingValues(Spacing.lg),
    val columnModifier: Modifier = Modifier,
    /** Draws the filter's icon, in its colour, before the title. */
    val titleIcon: FilterIcon? = null,
    val placement: DialogPlacement = DialogPlacement.SafeArea,
)

enum class DialogPlacement(
    internal val keepsToSafeArea: Boolean,
    internal val alignment: Alignment,
    internal val shape: Shape,
    internal val size: Modifier,
) {
  SafeArea(true, Alignment.Center, AppShapes.extraLarge, Modifier),
  /** Centred on the whole screen, for a dialog that keeps its own content to the safe area. */
  FullScreen(false, Alignment.Center, AppShapes.extraLarge, Modifier),
  EndPanel(
      false,
      Alignment.CenterEnd,
      AppShapes.extraLarge.copy(topEnd = CornerSize(0), bottomEnd = CornerSize(0)),
      Modifier.fillMaxHeight(),
  ),
  ;

  internal val properties =
      DialogProperties(
          usePlatformDefaultWidth = false,
          decorFitsSystemWindows = keepsToSafeArea,
          scrimAlpha = 0f,
      )
}

/**
 * Calls [onClose] when back is pressed. [content] receives the [FocusRequester] for its first
 * control.
 */
@Composable
fun AppDialog(
    onClose: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    options: DialogOptions = DialogOptions(),
    content: @Composable ColumnScope.(initialFocus: FocusRequester) -> Unit,
) {
  AppDialog(onClose, { DialogTitle(title, options.titleIcon) }, modifier, options, content)
}

/** A dialog's [title], after [icon] in the filter's colour when there is one. */
@Composable
internal fun DialogTitle(title: String, icon: FilterIcon?, modifier: Modifier = Modifier) {
  DialogTitle(title, icon?.drawable, modifier, icon?.hue ?: LocalContentColor.current)
}

/** A dialog's [title], after [icon] in [tint] when there is one. */
@Composable
internal fun DialogTitle(
    title: String,
    @DrawableRes icon: Int?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
  Row(
      modifier,
      horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    icon?.let {
      Icon(
          painterResource(it),
          contentDescription = null,
          Modifier.size(TitleIconSize),
          tint = tint,
      )
    }
    Text(title, style = MaterialTheme.typography.headlineSmall)
  }
}

@Composable
fun AppDialog(
    onClose: () -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    options: DialogOptions = DialogOptions(),
    content: @Composable ColumnScope.(initialFocus: FocusRequester) -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  Dialog(onDismissRequest = onClose, properties = options.placement.properties) {
    Box(
        Modifier.fillMaxSize()
            .background(colors.scrim.copy(alpha = SCRIM_ALPHA))
            .onKeyEvent { event ->
              if (event.key != Key.Back) return@onKeyEvent false
              if (event.type == KeyEventType.KeyUp) onClose()
              true
            }
            .then(
                if (options.placement.keepsToSafeArea) {
                  Modifier.padding(
                      horizontal = Spacing.safeAreaHorizontal,
                      vertical = Spacing.safeAreaVertical,
                  )
                } else {
                  Modifier
                },
            )
            .then(modifier),
        contentAlignment = options.placement.alignment,
    ) {
      Surface(
          modifier = options.placement.size,
          shape = options.placement.shape,
          colors =
              SurfaceDefaults.colors(
                  containerColor = colors.surface,
                  contentColor = colors.onSurface,
              ),
      ) {
        val initialFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) { initialFocus.requestFocus() }
        Column(
            Modifier.padding(options.padding).then(options.columnModifier),
            verticalArrangement = Arrangement.spacedBy(options.contentSpacing),
        ) {
          header()
          content(initialFocus)
        }
      }
    }
  }
}
