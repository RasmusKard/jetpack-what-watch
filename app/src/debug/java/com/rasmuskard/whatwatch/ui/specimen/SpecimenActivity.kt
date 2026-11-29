package com.rasmuskard.whatwatch.ui.specimen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import com.rasmuskard.whatwatch.ui.theme.AppTheme

/**
 * A debug screen that shows [specimen] in the app's theme. Each specimen gets a one-line subclass,
 * so it has its own activity to start with `adb shell am start`.
 */
abstract class SpecimenActivity(private val specimen: @Composable () -> Unit) :
    ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContent { AppTheme { specimen() } }
  }
}
