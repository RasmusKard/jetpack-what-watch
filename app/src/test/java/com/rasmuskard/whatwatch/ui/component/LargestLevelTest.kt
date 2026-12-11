package com.rasmuskard.whatwatch.ui.component

import org.junit.Assert.assertEquals
import org.junit.Test

class LargestLevelTest {
  @Test
  fun `finds the last level that fits`() {
    assertEquals(37, largestLevel(100) { it <= 37 })
  }

  @Test
  fun `returns the bound when every level fits, even an unbounded one`() {
    assertEquals(Int.MAX_VALUE, largestLevel(Int.MAX_VALUE) { true })
  }
}
