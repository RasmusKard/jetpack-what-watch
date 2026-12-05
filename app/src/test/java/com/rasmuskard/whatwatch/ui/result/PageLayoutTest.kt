package com.rasmuskard.whatwatch.ui.result

import org.junit.Assert.assertEquals
import org.junit.Test

class PageLayoutTest {
  @Test
  fun `keeps widths that fit`() {
    assertEquals(listOf(100, 200, 150), fitted(listOf(100, 200, 150), room = 450))
  }

  @Test
  fun `shrinks only the widest when they need more room`() {
    assertEquals(listOf(100, 170, 150), fitted(listOf(100, 200, 150), room = 420))
  }

  @Test
  fun `shrinks the widest to a common width when one alone is not enough`() {
    assertEquals(listOf(100, 125, 125), fitted(listOf(100, 200, 150), room = 350))
  }
}
