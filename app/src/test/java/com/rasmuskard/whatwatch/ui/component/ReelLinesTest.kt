package com.rasmuskard.whatwatch.ui.component

import org.junit.Assert.assertEquals
import org.junit.Test

class ReelLinesTest {
  @Test
  fun `puts each number on its own line between the words around it`() {
    assertEquals(
        listOf("7.5" to true, "to" to false, "9.0" to true),
        reelLines("%1\$s to %2\$s", listOf("7.5", "9.0")).pairs(),
    )
  }

  @Test
  fun `keeps words before the number in front, as Estonian does`() {
    assertEquals(
        listOf("alates" to false, "5,0" to true),
        reelLines("alates %1\$s", listOf("5,0")).pairs(),
    )
  }

  @Test
  fun `takes the given number whatever the placeholder's conversion`() {
    assertEquals(
        listOf("100K" to true, "votes or more" to false),
        reelLines("%1\$,d votes or more", listOf("100K")).pairs(),
    )
  }

  @Test
  fun `reads a template without placeholders as one line of words`() {
    assertEquals(listOf("Any" to false), reelLines("Any", emptyList()).pairs())
  }

  private fun List<ReelLine>.pairs() = map { it.text to it.isNumber }
}
