package com.rasmuskard.whatwatch.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/** Opens [url] in whichever app handles it, and returns false when no app can. */
internal fun Context.openUrl(url: String): Boolean =
    try {
      startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
      true
    } catch (_: ActivityNotFoundException) {
      false
    }
