package com.rasmuskard.whatwatch.ui.trailer

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.ButtonKind
import com.rasmuskard.whatwatch.ui.component.LargeButton
import com.rasmuskard.whatwatch.ui.component.focusReach
import com.rasmuskard.whatwatch.ui.component.titleNameStyle
import com.rasmuskard.whatwatch.ui.theme.Spacing
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val LOADING_SWEEP_MILLIS = 1_200
private const val NAME_MAX_LINES = 3
private val LabelIconSize = 18.dp
private val LoadingBarWidth = 240.dp
private val LoadingSweepWidth = 96.dp

@Composable
internal fun LoadingMessage(trailer: Trailer) {
  Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
    LargeName(trailer)
    Spacer(Modifier.height(Spacing.lg))
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      LoadingBar()
      Text(
          stringResource(R.string.trailer_loading),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun LoadingBar() {
  val colors = MaterialTheme.colorScheme
  val sweep =
      rememberInfiniteTransition(label = "trailer-loading")
          .animateFloat(
              initialValue = 0f,
              targetValue = 1f,
              animationSpec =
                  infiniteRepeatable(tween(LOADING_SWEEP_MILLIS, easing = LinearEasing)),
              label = "trailer-loading-sweep",
          )
  Box(
      Modifier.width(LoadingBarWidth)
          .height(TrackHeight)
          .clip(CircleShape)
          .background(colors.surface),
  ) {
    Box(
        Modifier.width(LoadingSweepWidth)
            .height(TrackHeight)
            .offset {
              val travel = (LoadingBarWidth + LoadingSweepWidth).roundToPx()
              IntOffset((sweep.value * travel).roundToInt() - LoadingSweepWidth.roundToPx(), 0)
            }
            .background(colors.onSurfaceVariant, CircleShape),
    )
  }
}

@Composable
internal fun EndMessage(trailer: Trailer, actions: TrailerActions) {
  val back = remember { FocusRequester() }
  LaunchedEffect(Unit) { back.requestFocus() }
  val quiet = MaterialTheme.colorScheme.onSurfaceVariant
  Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(painterResource(R.drawable.ic_play), null, Modifier.size(LabelIconSize), tint = quiet)
      Text(
          stringResource(R.string.trailer_over),
          style = MaterialTheme.typography.titleSmall,
          color = quiet,
      )
    }
    LargeName(trailer)
    Spacer(Modifier.height(Spacing.xl))
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
      LargeButton(
          stringResource(R.string.trailer_back),
          actions.onBack,
          Modifier.ringRoomAtStart().focusRequester(back),
          kind = ButtonKind.Main,
          icon = R.drawable.ic_chevron_left,
      )
      LargeButton(
          stringResource(R.string.trailer_watch_again),
          actions.onWatchAgain,
          icon = R.drawable.ic_replay,
      )
    }
  }
}

private fun Modifier.ringRoomAtStart() = layout { measurable, constraints ->
  val placeable = measurable.measure(constraints)
  val room = ceil(focusReach(placeable.width.toDp()).toPx()).toInt()
  layout(placeable.width + room, placeable.height) { placeable.placeRelative(room, 0) }
}

@Composable
private fun LargeName(trailer: Trailer) {
  val year = stringResource(R.string.trailer_year, trailer.year)
  val quiet = MaterialTheme.colorScheme.onSurfaceVariant
  Text(
      buildAnnotatedString {
        append(trailer.name)
        append(' ')
        withStyle(SpanStyle(color = quiet, fontWeight = FontWeight.SemiBold)) { append(year) }
      },
      style = titleNameStyle(trailer.name),
      maxLines = NAME_MAX_LINES,
      overflow = TextOverflow.Ellipsis,
  )
}
