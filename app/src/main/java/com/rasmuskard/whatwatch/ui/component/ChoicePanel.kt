package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.RadioButton
import androidx.tv.material3.RadioButtonDefaults
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.ui.theme.ButtonShape
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val PanelWidth = 380.dp
private val PanelPadding =
    PaddingValues(
        start = Spacing.lg,
        top = Spacing.safeAreaVertical,
        end = Spacing.safeAreaHorizontal,
        bottom = Spacing.safeAreaVertical,
    )
private val ChoicePadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.md)

/**
 * The rows of a [ChoicePanel]: [all] in order under [label], each named by [name], with [chosen]
 * marked.
 */
internal class Choices<T>(
    val all: List<T>,
    val chosen: T,
    val label: String? = null,
    val name: @Composable (T) -> String,
)

/**
 * A panel along the screen's end edge, titled [title] after [icon], that lists [choices] as radio
 * rows. Focus starts on the chosen row. Back closes [panel].
 */
@Composable
internal fun <T> ChoicePanel(
    title: String,
    @DrawableRes icon: Int,
    choices: Choices<T>,
    onChoose: (T) -> Unit,
    panel: DialogLauncher,
) {
  val options =
      DialogOptions(
          padding = PanelPadding,
          columnModifier = Modifier.width(PanelWidth - Spacing.lg - Spacing.safeAreaHorizontal),
          placement = DialogPlacement.EndPanel,
      )
  AppDialog(panel::close, { DialogTitle(title, icon) }, options = options) { chosenRow ->
    ChoiceRows(choices, onChoose, chosenRowModifier = Modifier.focusRequester(chosenRow))
  }
}

/** [choices] as radio rows under their label, the chosen row taking [chosenRowModifier]. */
@Composable
internal fun <T> ChoiceRows(
    choices: Choices<T>,
    onChoose: (T) -> Unit,
    modifier: Modifier = Modifier,
    chosenRowModifier: Modifier = Modifier,
) {
  Column(
      modifier.selectableGroup(),
      verticalArrangement = Arrangement.spacedBy(Spacing.sm),
  ) {
    choices.label?.let {
      Text(
          it,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    choices.all.forEach { choice ->
      val current = choice == choices.chosen
      Choice(
          choices.name(choice),
          current,
          { onChoose(choice) },
          if (current) chosenRowModifier else Modifier,
      )
    }
  }
}

@Composable
private fun Choice(
    name: String,
    current: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  FocusButton(
      onClick = onClick,
      look = ButtonLook(if (current) chosenLook() else otherLook(), ButtonShape, ChoicePadding),
      modifier =
          modifier.fillMaxWidth().semantics {
            role = Role.RadioButton
            selected = current
          },
  ) {
    RadioButton(
        selected = current,
        onClick = null,
        colors =
            RadioButtonDefaults.colors(
                selectedColor = LocalContentColor.current,
                unselectedColor = MaterialTheme.colorScheme.border,
            ),
    )
    Spacer(Modifier.width(Spacing.xs))
    Text(name, Modifier.weight(1f))
  }
}

@Composable
@ReadOnlyComposable
private fun chosenLook(): RestLook {
  val colors = MaterialTheme.colorScheme
  return RestLook(colors.background, colors.onBackground, colors.border)
}

@Composable
@ReadOnlyComposable
private fun otherLook() =
    RestLook(Color.Transparent, MaterialTheme.colorScheme.onSurface, Color.Transparent)
