package com.rasmuskard.whatwatch.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseNotesTest {
  @Test
  fun `a release-please body gives its features as new and its bug fixes as fixed, without links`() {
    val body = checkNotNull(javaClass.getResource("/data/release_please_v0.3.0.md")).readText()

    assertEquals(
        ReleaseNotes(
            new = listOf("Add Estonian with a language toggle"),
            fixed = listOf("Make the Estonian wording more natural"),
        ),
        ReleaseNotes.parse(body),
    )
  }

  @Test
  fun `a body with only bug fixes gives only fixed items`() {
    val body =
        """
        ## [0.3.1](https://github.com/o/r/compare/v0.3.0...v0.3.1) (2026-12-06)


        ### Bug Fixes

        * Keep focus on Roll after deleting the last preset ([#120](https://github.com/o/r/issues/120)) ([1a2b3c4](https://github.com/o/r/commit/1a2b3c4d))
        * Say [what failed](https://example.com/help) in the error ([5d6e7f8](https://github.com/o/r/commit/5d6e7f8a))
        """
            .trimIndent()

    assertEquals(
        ReleaseNotes(
            fixed =
                listOf(
                    "Keep focus on Roll after deleting the last preset",
                    "Say what failed in the error",
                ),
        ),
        ReleaseNotes.parse(body),
    )
  }

  @Test
  fun `a body with neither section, like GitHub's generated notes, gives no items`() {
    val body =
        """
        ## What's Changed
        * feat: Play trailers inside the app by @someone in https://github.com/o/r/pull/98

        ### Documentation

        * Tighten the README ([#100](https://github.com/o/r/issues/100))
        """
            .trimIndent()

    assertEquals(ReleaseNotes(), ReleaseNotes.parse(body))
  }
}
