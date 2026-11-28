package com.rasmuskard.whatwatch

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.DataModule
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.TitleRepository
import com.rasmuskard.whatwatch.data.TitleType
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
@UninstallModules(DataModule::class)
class AppTest {
  @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)

  @get:Rule(order = 1) val composeTestRule = createAndroidComposeRule<MainActivity>()

  private val names = listOf("Fake Movie One", "Fake Series Two")

  @BindValue
  @JvmField
  val repository: TitleRepository =
      object : TitleRepository {
        override suspend fun randomTitles() =
            ApiResult.Success(
                names.mapIndexed { index, name ->
                  Title(
                      id = TitleId("tt${index + 1}"),
                      name = name,
                      type = TitleType.entries[index],
                      year = 2001 + index,
                      runtimeMinutes = 90,
                      rating = 7.5,
                      votes = 1,
                      genres = emptyList(),
                      plot = null,
                      posterUrl = null,
                      plexUrl = null,
                  )
                },
            )
      }

  @Test
  fun startsOnTheHomeScreenWithTheFetchedTitles() {
    names.forEach { composeTestRule.onNodeWithText(it, substring = true).assertIsDisplayed() }
  }
}
