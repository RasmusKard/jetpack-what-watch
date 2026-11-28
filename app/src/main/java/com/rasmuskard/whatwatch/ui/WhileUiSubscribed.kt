package com.rasmuskard.whatwatch.ui

import kotlinx.coroutines.flow.SharingStarted

private const val STOP_TIMEOUT_MILLIS = 5_000L

/**
 * Keeps a UI state flow running briefly after its last collector leaves, so a configuration change
 * does not restart it.
 */
val WhileUiSubscribed: SharingStarted = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS)
