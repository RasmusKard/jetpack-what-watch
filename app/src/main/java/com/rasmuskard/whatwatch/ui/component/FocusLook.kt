package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border

/**
 * The focus look that buttons and chips share: they grow by [FOCUSED_SCALE] and fill with the focus
 * colour, and the [restBorder] they show without focus goes away.
 */
internal const val FOCUSED_SCALE = 1.05f

private val RestBorderWidth = 1.dp

internal fun restBorder(color: Color, shape: Shape): Border =
    Border(BorderStroke(RestBorderWidth, color), shape = shape)
