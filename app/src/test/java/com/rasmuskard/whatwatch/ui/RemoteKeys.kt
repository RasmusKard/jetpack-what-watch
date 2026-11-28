package com.rasmuskard.whatwatch.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey

internal fun SemanticsNodeInteractionsProvider.pressRemote(key: Key) {
  val dialogOpen = onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty()
  val target = if (dialogOpen) onNode(isDialog()) else onRoot()
  target.performKeyInput { pressKey(key) }
}
