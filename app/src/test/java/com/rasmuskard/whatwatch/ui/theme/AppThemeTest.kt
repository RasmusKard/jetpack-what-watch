package com.rasmuskard.whatwatch.ui.theme

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.ResourceFont
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.tv.material3.Typography
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppThemeTest {
  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `has no text style smaller than 12 sp`() {
    assertEquals(
        emptyMap<String, TextUnit>(),
        textStyles().mapValues { it.value.fontSize }.filterValues { it < 12.sp },
    )
  }

  @Test
  fun `a single line of every style is exactly its line height tall`() {
    lateinit var styles: Map<String, TextStyle>
    composeTestRule.setContent {
      AppTheme {
        styles = MaterialTheme.typography.byName()
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1f)) {
          Column(Modifier.verticalScroll(rememberScrollState())) {
            styles.forEach { (name, style) ->
              Text("Ag 0123", Modifier.testTag(name), style = style)
            }
          }
        }
      }
    }

    val heights = styles.mapValues { (name, _) ->
      composeTestRule.onNodeWithTag(name).getUnclippedBoundsInRoot().height
    }
    assertEquals(styles.mapValues { it.value.lineHeight.value.dp }, heights)
  }

  @Test
  fun `every line height is a multiple of 4 sp`() {
    assertEquals(
        emptyMap<String, TextUnit>(),
        textStyles().mapValues { it.value.lineHeight }.filterValues { it.value % 4 != 0f },
    )
  }

  @Test
  fun `every style uses a bundled font`() {
    val resources = ApplicationProvider.getApplicationContext<Context>().resources
    val notBundled =
        textStyles().filterValues { style ->
          val fonts = (style.fontFamily as? FontListFontFamily)?.fonts.orEmpty()
          fonts.isEmpty() ||
              fonts.any {
                it !is ResourceFont || resources.getResourceTypeName(it.resId) != "font"
              }
        }
    assertEquals(emptySet<String>(), notBundled.keys)
  }

  private fun textStyles(): Map<String, TextStyle> {
    lateinit var styles: Map<String, TextStyle>
    composeTestRule.setContent { AppTheme { styles = MaterialTheme.typography.byName() } }
    return styles
  }

  private fun Typography.byName(): Map<String, TextStyle> =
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
          "roll" to AppTextStyles.roll,
          "factValue" to AppTextStyles.factValue,
          "wordmark" to AppTextStyles.wordmark,
          "attribution" to AppTextStyles.attribution,
      )
}
