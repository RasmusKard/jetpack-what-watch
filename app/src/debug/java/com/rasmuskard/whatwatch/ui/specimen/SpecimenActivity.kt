package com.rasmuskard.whatwatch.ui.specimen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rasmuskard.whatwatch.ui.component.focusReach
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame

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

/** [ScreenFrame] with room inside the safe area for the focus look of a component up to 320 dp. */
@Composable
internal fun SpecimenFrame(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
  ScreenFrame(modifier) { Box(Modifier.padding(focusReach(320.dp)), content = content) }
}
