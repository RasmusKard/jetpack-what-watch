package com.rasmuskard.whatwatch

import org.junit.Assert.assertFalse
import org.junit.Test

class SamplesTest {
  @Test
  fun `sample titles fill every field, so an exploration shows what each does to the layout`() {
    sampleTitles.forEach { assertFalse(it.toString(), "=null" in it.toString()) }
  }
}
