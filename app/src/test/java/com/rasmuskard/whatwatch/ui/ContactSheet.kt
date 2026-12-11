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
 * label, so variants and their states can be compared side by side. A ruler runs down the middle of
 * each gap between columns and across each gap between rows. Shots are copied when added. Every
 * shot is [cellWidth] by [cellHeight] px; by default the whole 960 by 540 dp TV screen at 2 px per
 * dp, so all whole-screen sheets share one scale.
 */
internal class ContactSheet(
    private val columns: Int = 2,
    private val cellWidth: Int = SHOT_WIDTH,
    private val cellHeight: Int = SHOT_HEIGHT,
) {
  private val shots = mutableListOf<Pair<String, Bitmap>>()

  /** Throws unless [shot] is [cellWidth] by [cellHeight] px. */
  fun add(label: String, shot: Bitmap) {
    require(shot.width == cellWidth && shot.height == cellHeight) {
      "\"$label\" is ${shot.width}x${shot.height} px; this sheet takes shots of " +
          "${cellWidth}x$cellHeight px"
    }
    shots += label to shot.copy(Bitmap.Config.ARGB_8888, false)
  }

  /** Writes the grid to [file], creating its folders, and returns [file]. */
  fun writeTo(file: File): File {
    check(shots.isNotEmpty()) { "no shots to lay out" }
    val rows = (shots.size + columns - 1) / columns
    val sheet =
        Bitmap.createBitmap(
            columns * cellWidth + (columns + 1) * GAP,
            rows * (LABEL + cellHeight) + (rows + 1) * GAP,
            Bitmap.Config.ARGB_8888,
        )
    val canvas = Canvas(sheet)
    canvas.drawColor(Palette.Aubergine.toArgb())
    val ruler = Paint().apply { color = Palette.Dusk.toArgb() }
    for (column in 1 until columns) {
      val x = column * (cellWidth + GAP) + GAP / 2f
      canvas.drawRect(x - RULER / 2f, 0f, x + RULER / 2f, sheet.height.toFloat(), ruler)
    }
    for (row in 1 until rows) {
      val y = row * (LABEL + cellHeight + GAP) + GAP / 2f
      canvas.drawRect(0f, y - RULER / 2f, sheet.width.toFloat(), y + RULER / 2f, ruler)
    }
    val text = labelPaint()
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

    /** How wide [label] draws over a shot, in px. */
    fun labelWidth(label: String): Int = kotlin.math.ceil(labelPaint().measureText(label)).toInt()

    private fun labelPaint() =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Palette.Linen.toArgb()
          textSize = TEXT_SIZE
          typeface = Typeface.DEFAULT_BOLD
        }

    const val GAP = 32
    const val LABEL = 48
    private const val RULER = 4
    private const val TEXT_SIZE = 32f
  }
}
