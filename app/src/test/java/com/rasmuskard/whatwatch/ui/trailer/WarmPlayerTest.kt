package com.rasmuskard.whatwatch.ui.trailer

import android.content.ComponentCallbacks2
import androidx.activity.ComponentActivity
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric

@RunWith(AndroidJUnit4::class)
class WarmPlayerTest {
  private val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
  private val warmPlayer = WarmPlayer(activity, activity.lifecycle)

  @Test
  fun `drops the parked player when the app leaves the screen`() {
    warmPlayer.prepare("a")
    val parked = warmPlayer.show()
    warmPlayer.hide()

    warmPlayer.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN)

    assertNull(warmPlayer.parkedView)
    assertNotSame(parked, warmPlayer.show())
  }

  @Test
  fun `keeps the parked player under moderate memory pressure`() {
    warmPlayer.prepare("a")

    warmPlayer.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE)

    assertSame(warmPlayer.parkedView, warmPlayer.show())
  }

  @Test
  fun `keeps the player on screen through memory pressure, and parks it after`() {
    warmPlayer.prepare("a")
    val shown = warmPlayer.show()

    warmPlayer.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND)

    assertNull(warmPlayer.parkedView)
    assertSame(shown, warmPlayer.show())
    warmPlayer.hide()
    assertSame(shown, warmPlayer.parkedView)
  }
}
