package com.rasmuskard.whatwatch

import android.graphics.BitmapFactory
import coil3.asImage
import java.net.URI

/** The test resource at the path of the URL [data], such as `/posters/charade-1963.jpg`. */
internal fun posterImage(data: Any) =
    checkNotNull(FakeImageLoaderRule::class.java.getResourceAsStream(URI(data.toString()).path))
        .use { BitmapFactory.decodeStream(it).asImage() }
