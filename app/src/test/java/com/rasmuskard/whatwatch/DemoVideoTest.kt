package com.rasmuskard.whatwatch

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.asImage
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoboVideoOptions
import com.github.takahirom.roborazzi.RoboVideoRecorderScope
import com.github.takahirom.roborazzi.recordScreenRoboVideo
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.DataModule
import com.rasmuskard.whatwatch.data.FakeReleaseRepository
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.FilterPresetStore
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.InMemoryFilterPresetStore
import com.rasmuskard.whatwatch.data.InMemoryLastFiltersStore
import com.rasmuskard.whatwatch.data.LastFiltersStore
import com.rasmuskard.whatwatch.data.ReleaseRepository
import com.rasmuskard.whatwatch.data.TitleRepository
import com.rasmuskard.whatwatch.data.TitleType
import com.rasmuskard.whatwatch.data.fakeTitle
import com.rasmuskard.whatwatch.ui.pressRemote
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import okhttp3.OkHttpClient
import org.junit.Assume.assumeTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Records the README's demo of the app to [OUTPUT]. Runs only with `-Pdemo`: see `npm run demo`.
 */
@HiltAndroidTest
@UninstallModules(DataModule::class)
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@OptIn(ExperimentalRoborazziApi::class)
class DemoVideoTest {
  @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)

  @get:Rule(order = 1) val imageLoaderRule = FakeImageLoaderRule(image = ::samplePoster)

  @get:Rule(order = 2)
  val composeTestRule =
      createAndroidComposeRule<MainActivity>(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  private val fakeTitles = FakeTitleRepository()

  @BindValue @JvmField val titles: TitleRepository = fakeTitles

  @BindValue @JvmField val releases: ReleaseRepository = FakeReleaseRepository()

  @BindValue @JvmField val presets: FilterPresetStore = InMemoryFilterPresetStore()

  @BindValue @JvmField val lastFilters: LastFiltersStore = InMemoryLastFiltersStore()

  @BindValue @JvmField val client = OkHttpClient()

  @Test
  fun `records the demo`() {
    listOf(48_112, 31_870, 22_446, 17_925).forEach {
      fakeTitles.respondCount(ApiResult.Success(it))
    }
    fakeTitles.respond(ApiResult.Success(demoTitles))
    demoTitles.forEach { fakeTitles.respondTrailer(it.id, ApiResult.Success(TRAILER_URL)) }

    recordScreenRoboVideo(composeTestRule, OUTPUT, RoboVideoOptions(fps = FPS)) {
      delay(GLANCE_MILLIS)
      press(List(2) { Key.DirectionLeft } + Key.DirectionCenter)
      press(List(3) { Key.DirectionUp } + Key.DirectionCenter)
      press(List(2) { Key.DirectionRight } + Key.DirectionCenter)
      delay(READ_MILLIS)
      press(listOf(Key.DirectionCenter))
      delay(READ_MILLIS)
      press(listOf(Key.DirectionUp))
      delay(GLANCE_MILLIS)
    }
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
private const val TRAILER_URL = "https://www.youtube.com/watch?v=demo"

private fun samplePoster() =
    ApplicationProvider.getApplicationContext<Context>().assets.open("sample_poster.jpg").use {
      BitmapFactory.decodeStream(it).asImage()
    }

private val demoTitles =
    listOf(
        fakeTitle(1, "The Long Quiet", plexUrl = "https://watch.plex.tv/movie/the-long-quiet")
            .copy(
                year = 2019,
                runtimeMinutes = 118,
                rating = 7.6,
                votes = 84_210,
                genres = listOf(Genre.Drama, Genre.Mystery, Genre.SciFi),
                plot =
                    "A radio operator at a remote tracking station starts hearing a voice on a " +
                        "frequency nobody has used since the last crewed flight to the Moon.",
                posterUrl = "https://image.invalid/the-long-quiet.jpg",
            ),
        fakeTitle(2, "Saltwater Kings", plexUrl = "https://watch.plex.tv/show/saltwater-kings")
            .copy(
                type = TitleType.TvSeries,
                year = 2021,
                runtimeMinutes = 52,
                rating = 7.9,
                votes = 41_532,
                genres = listOf(Genre.Crime, Genre.Drama),
                plot =
                    "Two brothers keeping a failing fishing business afloat get pulled into a " +
                        "smuggling ring that runs along the coast they grew up on.",
                posterUrl = "https://image.invalid/saltwater-kings.jpg",
            ),
    )
