package com.rasmuskard.whatwatch

import coil3.ColorImage
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.request.ErrorResult
import coil3.test.FakeImageLoaderEngine
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Answers every image request with a blank image, so tests never reach the network. A request for
 * [FAILING_URL] fails instead.
 */
class FakeImageLoaderRule : TestWatcher() {
  private val requested = CopyOnWriteArrayList<Any>()

  /** The data of every image request made so far, in request order. */
  val requestedData: List<Any>
    get() = requested

  override fun starting(description: Description) {
    val engine =
        FakeImageLoaderEngine.Builder()
            .addInterceptor { chain ->
              requested.add(chain.request.data)
              null
            }
            .intercept({ it == FAILING_URL }) {
              ErrorResult(null, it.request, IOException("$FAILING_URL fails by design"))
            }
            .default(ColorImage())
            .build()
    SingletonImageLoader.setUnsafe { context ->
      ImageLoader.Builder(context).components { add(engine) }.build()
    }
  }

  override fun finished(description: Description) = SingletonImageLoader.reset()

  companion object {
    const val FAILING_URL = "https://image.invalid/fails.jpg"
  }
}
