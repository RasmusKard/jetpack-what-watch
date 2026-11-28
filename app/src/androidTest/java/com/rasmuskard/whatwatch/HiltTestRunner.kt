package com.rasmuskard.whatwatch

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import coil3.ColorImage
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.test.FakeImageLoaderEngine
import dagger.hilt.android.testing.HiltTestApplication

class HiltTestRunner : AndroidJUnitRunner() {
  override fun newApplication(
      cl: ClassLoader?,
      className: String?,
      context: Context?,
  ): Application = super.newApplication(cl, HiltTestApplication::class.java.name, context)

  override fun callApplicationOnCreate(app: Application) {
    SingletonImageLoader.setUnsafe { context ->
      ImageLoader.Builder(context)
          .components { add(FakeImageLoaderEngine.Builder().default(ColorImage()).build()) }
          .build()
    }
    super.callApplicationOnCreate(app)
  }
}
