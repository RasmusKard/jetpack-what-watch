package com.rasmuskard.whatwatch.ui.theme

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppThemeTest {
  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `has no text style smaller than 12 sp`() {
    lateinit var typography: Typography
    composeTestRule.setContent { AppTheme { typography = MaterialTheme.typography } }

    val sizes =
        with(typography) {
          mapOf(
              "displayLarge" to displayLarge,
              "displayMedium" to displayMedium,
              "displaySmall" to displaySmall,
              "headlineLarge" to headlineLarge,
              "headlineMedium" to headlineMedium,
              "headlineSmall" to headlineSmall,
              "titleLarge" to titleLarge,
              "titleMedium" to titleMedium,
              "titleSmall" to titleSmall,
              "bodyLarge" to bodyLarge,
              "bodyMedium" to bodyMedium,
              "bodySmall" to bodySmall,
              "labelLarge" to labelLarge,
              "labelMedium" to labelMedium,
              "labelSmall" to labelSmall,
          )
        }
    assertEquals(
        emptyMap<String, TextUnit>(),
        sizes.mapValues { it.value.fontSize }.filterValues { it < 12.sp },
    )
  }
}
