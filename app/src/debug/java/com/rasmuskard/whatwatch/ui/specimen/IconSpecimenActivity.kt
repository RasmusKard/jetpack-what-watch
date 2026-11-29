package com.rasmuskard.whatwatch.ui.specimen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.rasmuskard.whatwatch.ui.theme.AppTheme

class IconSpecimenActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContent { AppTheme { IconSpecimen() } }
  }
}
