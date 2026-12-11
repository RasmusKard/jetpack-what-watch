package com.rasmuskard.whatwatch.ui.component

/** The largest level in 0..[high] that [fits], which must hold at 0 and stop holding past it. */
internal fun largestLevel(high: Int, fits: (level: Int) -> Boolean): Int {
  var low = 0
  var top = high
  while (low < top) {
    val level = top - (top - low) / 2
    if (fits(level)) low = level else top = level - 1
  }
  return low
}
