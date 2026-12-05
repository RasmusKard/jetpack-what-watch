package com.rasmuskard.whatwatch

import coil3.ColorImage
import coil3.Image
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.request.ErrorResult
import coil3.request.SuccessResult
import coil3.test.FakeImageLoaderEngine
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Answers every image request with the image [image] returns for its data, by default a blank one,
 * so tests never reach the network. A request whose data matches [fails], by default only
 * [FAILING_URL], fails instead.
 */
class FakeImageLoaderRule(
    private val fails: (Any) -> Boolean = { it == FAILING_URL },
    private val image: (data: Any) -> Image = { ColorImage() },
) : TestWatcher() {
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
            .intercept(fails) {
              ErrorResult(null, it.request, IOException("${it.request.data} fails by design"))
            }
            .default { SuccessResult(image(it.request.data), it.request) }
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
