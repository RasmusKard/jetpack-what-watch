package com.rasmuskard.whatwatch.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ContactSheetTest {
  @get:Rule val folder = TemporaryFolder()

  @Test
  fun `lays three shots out two wide at half size`() {
    val sheet = ContactSheet(columns = 2)
    listOf(Color.RED, Color.GREEN, Color.BLUE).forEachIndexed { index, color ->
      sheet.add("Shot $index", solid(color))
    }

    val png = BitmapFactory.decodeFile(sheet.writeTo(File(folder.root, "a/sheet.png")).path)

    assertEquals(2 * 100 + 3 * 32, png.width)
    assertEquals(2 * (48 + 50) + 3 * 32, png.height)
    assertEquals(Color.RED, png.getPixel(32 + 50, 32 + 48 + 25))
    assertEquals(Color.GREEN, png.getPixel(32 + 100 + 32 + 50, 32 + 48 + 25))
    assertEquals(Color.BLUE, png.getPixel(32 + 50, 2 * 32 + 48 + 50 + 48 + 25))
  }

  private fun solid(color: Int): Bitmap =
      Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
}
