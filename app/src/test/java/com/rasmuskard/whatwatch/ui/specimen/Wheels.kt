package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isDialog

/** The wheel a screen reader speaks as [spoken]. */
internal fun SemanticsNodeInteractionsProvider.wheel(spoken: String) =
    onNode(hasContentDescription(spoken))

/** The texts on the wheel spoken as [spoken], top to bottom, with "" for an empty neighbour. */
internal fun SemanticsNodeInteractionsProvider.wheelTexts(spoken: String): List<String> =
    wheel(spoken).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty().map {
      it.text
    }

/** The indices of the open dialog's text and described parts that lie outside the safe area. */
internal fun SemanticsNodeInteractionsProvider.dialogPartsOutsideSafeArea(): List<Int> {
  val parts = onAllNodes(hasAnyAncestor(isDialog()) and hasTextOrDescription)
  return parts.fetchSemanticsNodes().indices.filter { parts[it].isOutsideSafeArea() }
}

private val hasTextOrDescription =
    SemanticsMatcher.keyIsDefined(SemanticsProperties.Text) or
        SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)
