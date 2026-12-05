package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import java.text.DecimalFormat

private val Gap = 12.dp
private val SmallGap = 6.dp
private val SwatchSize = 16.dp
private val ShapeWidth = 48.dp
private val ShapeHeight = 28.dp
private const val COLUMNS = 3

@Composable
fun ThemeSpecimen(modifier: Modifier = Modifier) {
  ScreenFrame(modifier) {
    Row(
        modifier =
            Modifier.fillMaxSize().border(1.dp, MaterialTheme.colorScheme.border).padding(Gap),
        horizontalArrangement = Arrangement.spacedBy(Gap),
    ) {
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Gap)) {
          MaterialTheme.typography.textStyles().forEach {
            TypeSample(it, Modifier.alignByBaseline())
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(SmallGap)) {
          MaterialTheme.shapes.cornerShapes(DpSize(ShapeWidth, ShapeHeight)).forEach {
            ShapeSample(it)
          }
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
        InColumns(paletteColors()) { ColorSwatch(it) }
        InColumns(MaterialTheme.colorScheme.colorRoles()) { ColorSwatch(it) }
        InColumns(spacingSteps()) { SpacingSample(it) }
      }
    }
  }
}

@Composable
private fun TypeSample(token: ThemeToken<TextStyle>, modifier: Modifier = Modifier) {
  Row(modifier, horizontalArrangement = Arrangement.spacedBy(SmallGap)) {
    Text(token.name, Modifier.alignByBaseline(), style = token.value)
    Text(
        stringResource(R.string.specimen_size_sp, token.value.fontSize.value.formatted()),
        Modifier.alignByBaseline(),
        style = MaterialTheme.typography.labelSmall,
    )
  }
}

@Composable
private fun <T> InColumns(tokens: List<T>, item: @Composable (T) -> Unit) {
  Row(horizontalArrangement = Arrangement.spacedBy(Gap)) {
    tokens.chunked((tokens.size + COLUMNS - 1) / COLUMNS).forEach { column ->
      Column(verticalArrangement = Arrangement.spacedBy(SmallGap)) { column.forEach { item(it) } }
    }
  }
}

@Composable
private fun ColorSwatch(token: ThemeToken<Color>) {
  Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(SmallGap),
  ) {
    Box(
        Modifier.size(SwatchSize)
            .background(token.value)
            .border(1.dp, MaterialTheme.colorScheme.border),
    )
    Text(token.name, style = MaterialTheme.typography.labelSmall)
  }
}

@Composable
private fun ShapeSample(token: ThemeToken<CornerBasedShape>) {
  Column(verticalArrangement = Arrangement.spacedBy(SmallGap)) {
    Box(
        Modifier.size(ShapeWidth, ShapeHeight)
            .background(MaterialTheme.colorScheme.onSurfaceVariant, token.value),
    )
    Text(token.name, style = MaterialTheme.typography.labelSmall)
  }
}

@Composable
private fun SpacingSample(token: ThemeToken<Dp>) {
  Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(SmallGap),
  ) {
    Box(Modifier.size(token.value, SmallGap).background(MaterialTheme.colorScheme.onSurfaceVariant))
    Text(
        stringResource(R.string.specimen_token_dp, token.name, token.value.value.formatted()),
        style = MaterialTheme.typography.labelSmall,
    )
  }
}

private fun Float.formatted(): String = DecimalFormat("0.##").format(this)
