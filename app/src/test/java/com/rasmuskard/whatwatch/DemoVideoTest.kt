package com.rasmuskard.whatwatch

import android.graphics.BitmapFactory
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.asImage
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoboVideoOptions
import com.github.takahirom.roborazzi.RoboVideoRecorderScope
import com.github.takahirom.roborazzi.recordScreenRoboVideo
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.DataModule
import com.rasmuskard.whatwatch.data.FakeReleaseRepository
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.FilterPreset
import com.rasmuskard.whatwatch.data.FilterPresetStore
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.data.InMemoryFilterPresetStore
import com.rasmuskard.whatwatch.data.InMemoryLastFiltersStore
import com.rasmuskard.whatwatch.data.LastFiltersStore
import com.rasmuskard.whatwatch.data.ReleaseRepository
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.data.TitleRepository
import com.rasmuskard.whatwatch.data.fakeTitle
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.pressRemoteDown
import com.rasmuskard.whatwatch.ui.releaseRemote
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import java.net.URI
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@HiltAndroidTest
@UninstallModules(DataModule::class)
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@OptIn(ExperimentalRoborazziApi::class)
class DemoVideoTest {
  @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)

  @get:Rule(order = 1) val imageLoaderRule = FakeImageLoaderRule(image = ::poster)

  @get:Rule(order = 2)
  val composeTestRule =
      createAndroidComposeRule<MainActivity>(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  private val fakeTitles = FakeTitleRepository()

  @BindValue @JvmField val titles: TitleRepository = fakeTitles

  @BindValue @JvmField val releases: ReleaseRepository = FakeReleaseRepository()

  @BindValue
  @JvmField
  val presets: FilterPresetStore = InMemoryFilterPresetStore(listOf(FilterPreset(1, savedFilters)))

  @BindValue @JvmField val lastFilters: LastFiltersStore = InMemoryLastFiltersStore()

  @BindValue @JvmField val client = OkHttpClient()

  @Test
  fun `records the demo`() {
    listOf(48_112, 52_097).forEach { fakeTitles.respondCount(ApiResult.Success(it)) }
    fakeTitles.respond(ApiResult.Success(demoTitles))
    demoTitles.forEach { fakeTitles.respondTrailer(it.id, ApiResult.Success(TRAILER_URL)) }

    recordScreenRoboVideo(composeTestRule, OUTPUT, RoboVideoOptions(fps = FPS)) {
      delay(GLANCE_MILLIS)
      press(List(3) { Key.DirectionLeft } + Key.DirectionCenter)
      composeTestRule.pressRemoteDown(Key.DirectionDown)
      delay(HOLD_MILLIS)
      composeTestRule.releaseRemote(Key.DirectionDown)
      delay(STEP_MILLIS)
      press(listOf(Key.DirectionCenter) + List(3) { Key.DirectionRight } + Key.DirectionCenter)
      delay(READ_MILLIS)
      repeat(2) {
        press(listOf(Key.DirectionCenter))
        delay(READ_MILLIS)
      }
    }
    assertEquals(listOf(1965, 1920), fakeTitles.countRequests.map { it.years.min })
  }

  private fun RoboVideoRecorderScope.press(keys: List<Key>) = keys.forEach {
    composeTestRule.pressRemote(it)
    delay(STEP_MILLIS)
  }

  companion object {
    @BeforeClass
    @JvmStatic
    fun requireDemoFlag() {
      assumeTrue("Runs only with -Pdemo", System.getProperty("roborazzi.test.record").toBoolean())
    }
  }
}

private const val OUTPUT = "build/outputs/roborazzi/demo.png"
private const val FPS = 50
private const val STEP_MILLIS = 300L
private const val GLANCE_MILLIS = 400L
private const val READ_MILLIS = 1_500L
private const val HOLD_MILLIS = 940L
private const val TRAILER_URL = "https://www.youtube.com/watch?v=demo"

private fun poster(data: Any) =
    checkNotNull(DemoVideoTest::class.java.getResourceAsStream(URI(data.toString()).path)).use {
      BitmapFactory.decodeStream(it).asImage()
    }

private val savedFilters =
    Filters.Default.copy(
        kinds = TitleKinds.Movies,
        ratingTenths = Bounds(min = 70, max = null),
        years = Bounds(min = 1930, max = 1959),
        genres = mapOf(Genre.Comedy to GenreChoice.Included),
    )

private val demoTitles =
    listOf(
        fakeTitle(1, "The General", plexUrl = "https://watch.plex.tv/movie/the-general")
            .copy(
                year = 1926,
                runtimeMinutes = 78,
                rating = 8.1,
                votes = 106_932,
                genres = listOf(Genre.Action, Genre.Adventure, Genre.Comedy),
                plot =
                    "When Union spies steal his beloved locomotive, a Confederate train engineer " +
                        "chases it alone deep into enemy territory.",
                posterUrl = "https://image.invalid/posters/the-general-1926.jpg",
            ),
        fakeTitle(2, "His Girl Friday", plexUrl = "https://watch.plex.tv/movie/his-girl-friday")
            .copy(
                year = 1940,
                runtimeMinutes = 92,
                rating = 7.8,
                votes = 69_118,
                genres = listOf(Genre.Comedy, Genre.Drama, Genre.Romance),
                plot =
                    "A newspaper editor schemes to keep his star reporter, who is also his ex-wife, " +
                        "from quitting and remarrying by handing her one last big story.",
                posterUrl = "https://image.invalid/posters/his-girl-friday-1940.jpg",
            ),
        fakeTitle(3, "Charade", plexUrl = "https://watch.plex.tv/movie/charade")
            .copy(
                year = 1963,
                runtimeMinutes = 113,
                rating = 7.8,
                votes = 95_502,
                genres = listOf(Genre.Comedy, Genre.Mystery, Genre.Romance),
                plot =
                    "After her husband is murdered, a young widow in Paris is chased by several men " +
                        "who want the fortune he stole, while a charming stranger offers help.",
                posterUrl = "https://image.invalid/posters/charade-1963.jpg",
            ),
    )
