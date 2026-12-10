package com.rasmuskard.whatwatch.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import com.rasmuskard.whatwatch.ui.theme.Palette
import java.io.File

/**
 * Lays labelled screenshots out as one PNG grid, [columns] wide, each shot at half size under its
 * label, so variants and their states can be compared side by side. Shots are copied when added.
 */
internal class ContactSheet(private val columns: Int = 2) {
  private val shots = mutableListOf<Pair<String, Bitmap>>()

  fun add(label: String, shot: Bitmap) {
    shots += label to shot.copy(Bitmap.Config.ARGB_8888, false)
  }

  /** Writes the grid to [file], creating its folders, and returns [file]. */
  fun writeTo(file: File): File {
    check(shots.isNotEmpty()) { "no shots to lay out" }
    val cellWidth = shots.maxOf { it.second.width } / 2
    val cellHeight = shots.maxOf { it.second.height } / 2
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
      val image = Rect(left, top + LABEL, left + shot.width / 2, top + LABEL + shot.height / 2)
      canvas.drawBitmap(shot, null, image, Paint(Paint.FILTER_BITMAP_FLAG))
    }
    file.parentFile?.mkdirs()
    file.outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    return file
  }

  private companion object {
    const val GAP = 32
    const val LABEL = 48
    const val TEXT_SIZE = 32f
  }
}
