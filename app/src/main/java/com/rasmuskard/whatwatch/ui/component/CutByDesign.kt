package com.rasmuskard.whatwatch.ui.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics

/**
 * Set on text that its layout cuts short on purpose, such as a plot that keeps the lines that fit.
 */
internal val CutByDesign = SemanticsPropertyKey<Unit>("CutByDesign")

/** Marks this text [CutByDesign], so the screenshot checks accept its ellipsis. */
internal fun Modifier.cutByDesign(): Modifier = semantics { this[CutByDesign] = Unit }
