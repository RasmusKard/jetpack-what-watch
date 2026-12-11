package com.rasmuskard.whatwatch.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.KeyInjectionScope
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey

/** Longer than the test input's 500 ms key repeat delay, so the key repeats once at least. */
private const val HOLD_MILLIS = 600L

internal fun SemanticsNodeInteractionsProvider.pressRemote(key: Key) = sendToTop { pressKey(key) }

internal fun SemanticsNodeInteractionsProvider.holdRemote(key: Key) = sendToTop {
  pressKey(key, HOLD_MILLIS)
}

internal fun SemanticsNodeInteractionsProvider.pressRemoteDown(key: Key) = sendToTop {
  keyDown(key)
}

internal fun SemanticsNodeInteractionsProvider.releaseRemote(key: Key) = sendToTop { keyUp(key) }

private fun SemanticsNodeInteractionsProvider.sendToTop(input: KeyInjectionScope.() -> Unit) {
  val dialogs = onAllNodes(isDialog())
  val target = if (dialogs.fetchSemanticsNodes().isNotEmpty()) dialogs.onLast() else onRoot()
  target.performKeyInput(input)
}
