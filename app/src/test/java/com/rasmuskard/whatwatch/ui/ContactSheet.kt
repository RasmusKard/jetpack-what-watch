package com.rasmuskard.whatwatch.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import com.rasmuskard.whatwatch.ui.theme.Palette
import java.io.File

/**
 * Lays labelled screenshots out as one PNG grid, [columns] wide, each shot at full size under its
 * label, so variants and their states can be compared side by side. Shots are copied when added.
 * Every shot is the whole 960 by 540 dp TV screen at 2 px per dp, so all sheets share one scale.
 */
internal class ContactSheet(private val columns: Int = 2) {
  private val shots = mutableListOf<Pair<String, Bitmap>>()

  /** Throws unless [shot] is [SHOT_WIDTH] by [SHOT_HEIGHT] px, as [screenPixels] draws it. */
  fun add(label: String, shot: Bitmap) {
    require(shot.width == SHOT_WIDTH && shot.height == SHOT_HEIGHT) {
      "\"$label\" is ${shot.width}x${shot.height} px; a sheet takes whole-screen shots of " +
          "${SHOT_WIDTH}x$SHOT_HEIGHT px, as screenPixels() draws them with the display in " +
          "robolectric.properties"
    }
    shots += label to shot.copy(Bitmap.Config.ARGB_8888, false)
  }

  /** Writes the grid to [file], creating its folders, and returns [file]. */
  fun writeTo(file: File): File {
    check(shots.isNotEmpty()) { "no shots to lay out" }
    val cellWidth = SHOT_WIDTH
    val cellHeight = SHOT_HEIGHT
    val rows = (shots.size + columns - 1) / columns
    val sheet =
        Bitmap.createBitmap(
            columns * cellWidth + (columns + 1) * GAP,
            rows * (LABEL + cellHeight) + (rows + 1) * GAP,
            Bitmap.Config.ARGB_8888,
        )
    val canvas = Canvas(sheet)
    canvas.drawColor(Palette.Aubergine.toArgb())
    val text =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Palette.Linen.toArgb()
          textSize = TEXT_SIZE
          typeface = Typeface.DEFAULT_BOLD
        }
    shots.forEachIndexed { index, (label, shot) ->
      val left = GAP + (index % columns) * (cellWidth + GAP)
      val top = GAP + (index / columns) * (LABEL + cellHeight + GAP)
      canvas.drawText(label, left.toFloat(), top + TEXT_SIZE, text)
      canvas.drawBitmap(shot, left.toFloat(), (top + LABEL).toFloat(), null)
    }
    file.parentFile?.mkdirs()
    file.outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    return file
  }

  companion object {
    const val SHOT_WIDTH = 1920
    const val SHOT_HEIGHT = 1080

    private const val GAP = 32
    private const val LABEL = 48
    private const val TEXT_SIZE = 32f
  }
}
