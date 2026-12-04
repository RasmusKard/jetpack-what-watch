package com.rasmuskard.whatwatch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionTest {
  @Test
  fun `parses a version with or without a leading v`() {
    assertEquals(AppVersion(1, 2, 3), AppVersion.parse("v1.2.3"))
    assertEquals(AppVersion(1, 2, 3), AppVersion.parse("1.2.3"))
  }

  @Test
  fun `rejects two parts, a suffix and a part above 999`() {
    assertEquals(
        listOf(null, null, null),
        listOf("1.2", "1.2.3-rc1", "1000.0.0").map(AppVersion::parse),
    )
  }

  @Test
  fun `orders each part as a number`() {
    assertTrue(AppVersion(0, 10, 0) > AppVersion(0, 9, 0))
    assertTrue(AppVersion(1, 0, 0) > AppVersion(0, 999, 999))
    assertTrue(AppVersion(0, 1, 1) > AppVersion(0, 1, 0))
  }

  @Test
  fun `prints as X_Y_Z`() {
    assertEquals("0.2.0", AppVersion.parse("v0.2.0").toString())
  }
}
