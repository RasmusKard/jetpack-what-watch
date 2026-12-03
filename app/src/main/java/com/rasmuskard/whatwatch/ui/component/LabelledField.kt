package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.ui.theme.Spacing

/**
 * [label] as a quiet caption [labelWidth] wide, with [content] beside it on the caption's baseline.
 * Fields given the same [labelWidth] line their contents up in one column.
 */
@Composable
fun LabelledField(
    label: String,
    labelWidth: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
  Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
    Text(
        label,
        Modifier.width(labelWidth).alignByBaseline(),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Box(Modifier.alignByBaseline()) { content() }
  }
}

/** The width the widest of [labels] takes as a [LabelledField] caption. */
@Composable
fun labelWidth(labels: List<String>): Dp {
  val measurer = rememberTextMeasurer()
  val style = MaterialTheme.typography.bodySmall
  val widest = labels.maxOf { measurer.measure(it, style).size.width }
  return with(LocalDensity.current) { widest.toDp() }
}
