package com.rasmuskard.whatwatch.ui.trailer

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.DialogLauncher
import com.rasmuskard.whatwatch.ui.component.FOCUSED_SCALE
import com.rasmuskard.whatwatch.ui.component.FocusRingGap
import com.rasmuskard.whatwatch.ui.component.FocusRingWidth
import com.rasmuskard.whatwatch.ui.theme.Palette
import com.rasmuskard.whatwatch.ui.theme.Spacing
import kotlin.math.roundToInt

private const val SEEK_STEP_SECONDS = 10f
private const val SECONDS_PER_MINUTE = 60
internal val TrackHeight = 6.dp
private val DotSize = 16.dp
private val KnobSize = 36.dp
private val KnobIconSize = 18.dp
private val TimeWidth = 44.dp

@Composable
internal fun Controls(
    trailer: Trailer,
    state: TrailerUiState,
    actions: TrailerActions,
    subtitlesPanel: DialogLauncher,
    modifier: Modifier = Modifier,
) {
  Column(
      modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.extraLarge)
          .padding(Spacing.lg),
      verticalArrangement = Arrangement.spacedBy(Spacing.lg),
  ) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      NameLine(trailer, Modifier.weight(1f))
      if (state.tracks.isNotEmpty()) {
        AppButton(
            stringResource(
                R.string.trailer_subtitles_button,
                state.subtitles?.name ?: stringResource(R.string.trailer_subtitles_off),
            ),
            subtitlesPanel::open,
            Modifier.focusRequester(subtitlesPanel.returnFocus),
            icon = R.drawable.ic_subtitles,
        )
      }
    }
    SeekBar(state, actions)
  }
}

/** The name, cut to one line, and the year, which always shows. */
@Composable
private fun NameLine(trailer: Trailer, modifier: Modifier = Modifier) {
  val style = MaterialTheme.typography.titleLarge
  Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
    Text(
        trailer.name,
        Modifier.weight(1f, fill = false),
        style = style,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    Text(
        stringResource(R.string.trailer_year, trailer.year),
        style = style,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun SeekBar(state: TrailerUiState, actions: TrailerActions) {
  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(Unit) { focusRequester.requestFocus() }
  var focused by remember { mutableStateOf(false) }
  val colors = MaterialTheme.colorScheme
  val position by remember(state.second) { derivedStateOf { clock(state.second()) } }
  val length = clock(state.duration)
  val description = stringResource(R.string.trailer_position, position, length)
  val played = {
    if (state.duration > 0f) (state.second() / state.duration).coerceIn(0f, 1f) else 0f
  }
  Row(
      horizontalArrangement = Arrangement.spacedBy(Spacing.md),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(position, Modifier.width(TimeWidth), style = MaterialTheme.typography.labelMedium)
    Box(
        Modifier.weight(1f)
            .height(KnobSize)
            .focusRequester(focusRequester)
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent { event ->
              event.type == KeyEventType.KeyDown && barKey(event.key, actions)
            }
            .semantics { contentDescription = description }
            .focusable(),
        contentAlignment = Alignment.CenterStart,
    ) {
      Box(Modifier.fillMaxWidth().height(TrackHeight).background(colors.borderVariant, CircleShape))
      Box(
          Modifier.fillWidthTo(played)
              .height(TrackHeight)
              .background(colors.onSurface, CircleShape),
      )
      Knob(state.status == PlaybackStatus.Playing, focused, Modifier.centredAt(played))
    }
    Text(
        length,
        Modifier.width(TimeWidth),
        style = MaterialTheme.typography.labelMedium,
        color = colors.onSurfaceVariant,
        textAlign = TextAlign.End,
    )
  }
}

private fun barKey(key: Key, actions: TrailerActions): Boolean {
  when (key) {
    Key.DirectionLeft -> actions.onSeek(-SEEK_STEP_SECONDS)
    Key.DirectionRight -> actions.onSeek(SEEK_STEP_SECONDS)
    Key.DirectionCenter,
    Key.Enter,
    Key.NumPadEnter -> actions.onPlayPause()
    else -> return false
  }
  return true
}

/** Sizes the element to [fraction] of the width its parent gives it. */
private fun Modifier.fillWidthTo(fraction: () -> Float) = layout { measurable, constraints ->
  val width = (constraints.maxWidth * fraction()).roundToInt()
  val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
  layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

/** Places the element's centre at [fraction] of the width its parent gives it. */
private fun Modifier.centredAt(fraction: () -> Float) = layout { measurable, constraints ->
  val placeable = measurable.measure(constraints.copy(minWidth = 0))
  layout(constraints.maxWidth, placeable.height) {
    placeable.place((constraints.maxWidth * fraction()).roundToInt() - placeable.width / 2, 0)
  }
}

/**
 * A dot at the playing position. While the bar has focus it grows into a bubble in the focus ring
 * that shows what centre does: pause while [playing], else play.
 */
@Composable
private fun Knob(playing: Boolean, focused: Boolean, modifier: Modifier = Modifier) {
  val colors = MaterialTheme.colorScheme
  if (!focused) {
    Box(modifier.size(DotSize).background(colors.onSurface, CircleShape))
    return
  }
  Box(
      modifier
          .size(KnobSize)
          .graphicsLayer {
            scaleX = FOCUSED_SCALE
            scaleY = FOCUSED_SCALE
          }
          .drawBehind {
            drawCircle(
                Palette.Ice,
                radius = size.minDimension / 2 + (FocusRingGap + FocusRingWidth / 2).toPx(),
                style = Stroke(FocusRingWidth.toPx()),
            )
          }
          .background(colors.onSurface, CircleShape),
      contentAlignment = Alignment.Center,
  ) {
    Icon(
        painterResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play),
        stringResource(if (playing) R.string.trailer_pause else R.string.trailer_play),
        Modifier.size(KnobIconSize),
        tint = colors.background,
    )
  }
}

private fun clock(seconds: Float): String {
  val whole = seconds.toInt()
  return "${whole / SECONDS_PER_MINUTE}:${(whole % SECONDS_PER_MINUTE).toString().padStart(2, '0')}"
}
