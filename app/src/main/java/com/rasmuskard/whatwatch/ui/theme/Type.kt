package com.rasmuskard.whatwatch.ui.theme

import androidx.compose.ui.unit.sp
import androidx.tv.material3.Typography

internal val AppTypography: Typography =
    Typography().run { copy(labelSmall = labelSmall.copy(fontSize = 12.sp)) }
