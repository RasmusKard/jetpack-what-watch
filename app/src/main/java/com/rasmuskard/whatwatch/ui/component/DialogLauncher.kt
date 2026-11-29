package com.rasmuskard.whatwatch.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester

/**
 * Opens a dialog from the control that holds [returnFocus], and gives focus back to that control
 * when the dialog closes, so the remote lands where it left.
 */
@Stable
internal class DialogLauncher {
  var isOpen by mutableStateOf(false)
    private set

  /** Attach with `Modifier.focusRequester` to the control that opens the dialog. */
  val returnFocus = FocusRequester()

  fun open() {
    isOpen = true
  }

  fun close() {
    isOpen = false
    returnFocus.requestFocus()
  }
}

@Composable internal fun rememberDialogLauncher(): DialogLauncher = remember { DialogLauncher() }
