package com.rasmuskard.whatwatch.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.theme.Palette
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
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
  fun `lays three shots out two wide at full size`() {
    val sheet = ContactSheet(columns = 2)
    listOf(Color.RED, Color.GREEN, Color.BLUE).forEachIndexed { index, color ->
      sheet.add("Shot $index", solid(color))
    }

    val png = BitmapFactory.decodeFile(sheet.writeTo(File(folder.root, "a/sheet.png")).path)

    assertEquals(2 * 1920 + 3 * 32, png.width)
    assertEquals(2 * (48 + 1080) + 3 * 32, png.height)
    assertEquals(Color.RED, png.getPixel(32 + 960, 32 + 48 + 540))
    assertEquals(Color.GREEN, png.getPixel(32 + 1920 + 32 + 960, 32 + 48 + 540))
    assertEquals(Color.BLUE, png.getPixel(32 + 960, 2 * 32 + 48 + 1080 + 48 + 540))
  }

  @Test
  fun `lays shots out at the cell size it is given`() {
    val sheet = ContactSheet(columns = 2, cellWidth = 300, cellHeight = 100)
    sheet.add("Left", solid(Color.RED, width = 300, height = 100))
    sheet.add("Right", solid(Color.GREEN, width = 300, height = 100))

    val png = BitmapFactory.decodeFile(sheet.writeTo(File(folder.root, "strip.png")).path)

    assertEquals(2 * 300 + 3 * 32, png.width)
    assertEquals(48 + 100 + 2 * 32, png.height)
    assertEquals(Color.GREEN, png.getPixel(32 + 300 + 32 + 150, 32 + 48 + 50))
  }

  @Test
  fun `rules the gaps between columns and between rows, not the outer margin`() {
    val sheet = ContactSheet(columns = 2)
    repeat(4) { sheet.add("Shot $it", solid(Color.RED)) }

    val png = BitmapFactory.decodeFile(sheet.writeTo(File(folder.root, "ruled.png")).path)

    val betweenColumns = 32 + 1920 + 16
    val betweenRows = 32 + 48 + 1080 + 16
    assertEquals(Palette.Dusk.toArgb(), png.getPixel(betweenColumns, 32 + 48 + 540))
    assertEquals(Palette.Dusk.toArgb(), png.getPixel(32 + 960, betweenRows))
    assertEquals(Palette.Aubergine.toArgb(), png.getPixel(16, 32 + 48 + 540))
    assertEquals(Palette.Aubergine.toArgb(), png.getPixel(32 + 960, 16))
  }

  @Test
  fun `refuses a shot that is not the cell size`() {
    val error =
        assertThrows(IllegalArgumentException::class.java) {
          ContactSheet(cellWidth = 300, cellHeight = 100).add("Strip", solid(Color.RED))
        }

    assertTrue(error.message.orEmpty().startsWith("\"Strip\" is 1920x1080 px"))
  }

  @Test
  fun `refuses a shot that is not the whole TV screen`() {
    val error =
        assertThrows(IllegalArgumentException::class.java) {
          ContactSheet().add("Dialog", solid(Color.RED, width = 1200, height = 700))
        }

    assertTrue(error.message.orEmpty().startsWith("\"Dialog\" is 1200x700 px"))
  }

  private fun solid(
      color: Int,
      width: Int = ContactSheet.SHOT_WIDTH,
      height: Int = ContactSheet.SHOT_HEIGHT,
  ): Bitmap =
      Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
}
