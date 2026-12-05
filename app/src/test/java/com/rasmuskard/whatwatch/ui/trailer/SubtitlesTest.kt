package com.rasmuskard.whatwatch.ui.trailer

import org.junit.Assert.assertEquals
import org.junit.Test

class SubtitlesTest {
  @Test
  fun `reads YouTube's track list from the script's JSON string`() {
    val result =
        "\"[{\\\"languageCode\\\":\\\"en\\\",\\\"languageName\\\":\\\"English\\\"," +
            "\\\"displayName\\\":\\\"English\\\",\\\"kind\\\":\\\"\\\",\\\"id\\\":null}," +
            "{\\\"languageCode\\\":\\\"en\\\",\\\"displayName\\\":\\\"English (auto-generated)\\\"," +
            "\\\"kind\\\":\\\"asr\\\"}]\""

    assertEquals(
        listOf(
            SubtitleTrack("en", "English"),
            SubtitleTrack("en", "English (auto-generated)", kind = "asr"),
        ),
        parseTracks(result),
    )
  }

  @Test
  fun `gives no tracks for anything else the page returns`() {
    listOf(null, "null", "\"[]\"", "\"oops\"", "{}", "").forEach {
      assertEquals(it, emptyList<SubtitleTrack>(), parseTracks(it))
    }
  }

  @Test
  fun `passes a track to the player as a JSON literal, quotes escaped`() {
    assertEquals(
        "player.loadModule('captions');player.setOption('captions','track'," +
            "{\"languageCode\":\"en\",\"displayName\":\"It's \\\"on\\\"\"})",
        showScript(SubtitleTrack("en", "It's \"on\"")),
    )
  }

  @Test
  fun `turns subtitles off by unloading them`() {
    assertEquals("player.unloadModule('captions')", showScript(null))
  }
}
