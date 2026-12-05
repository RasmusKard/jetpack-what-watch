package com.rasmuskard.whatwatch.ui.component

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.ui.specimen.ReferencePresets
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PresetNameTest {
  private val resources = ApplicationProvider.getApplicationContext<Context>().resources

  @Test
  fun `names every row of the reference table, before fitting it to a width`() {
    assertEquals(
        listOf(
            "Horror, Movies, [star] 7.0+",
            "Comedy, TV shows, [calendar] 1990–1999",
            "Horror, TV shows, [star] 7.0+, [calendar] 1990+, [people] 20K+",
            "Action, Adventure +2, [star] 6.5+",
            "Western, [calendar] 1979 or earlier",
            "Movies, [star] up to 6.0",
            "[people] 50K+",
            "~~Romance~~",
            "[calendar] Any year",
        ),
        ReferencePresets.map(::written),
    )
  }

  @Test
  fun `puts included genres first and excluded genres last, each list cut to two names`() {
    val filters =
        Filters.Default.copy(kinds = TitleKinds.Movies)
            .withGenre(Genre.War, GenreChoice.Excluded)
            .withGenre(Genre.Drama, GenreChoice.Included)
            .withGenre(Genre.Crime, GenreChoice.Excluded)
            .withGenre(Genre.Horror, GenreChoice.Excluded)

    assertEquals("Drama, Movies, ~~Crime, Horror +1~~", written(filters))
  }

  @Test
  fun `writes each kind of bounds`() {
    assertEquals(
        listOf("[star] 6.0–8.0", "[star] Any rating", "[calendar] 1995", "[people] Any vote count"),
        listOf(
                Filters.Default.copy(ratingTenths = Bounds(min = 60, max = 80)),
                Filters.Default.copy(ratingTenths = Bounds(min = null, max = null)),
                Filters.Default.copy(years = Bounds(min = 1995, max = 1995)),
                Filters.Default.copy(minVotes = 0),
            )
            .map(::written),
    )
  }

  @Test
  fun `names the default filters as such`() {
    assertEquals("Default filters", written(Filters.Default))
  }

  @Test
  fun `names an icon's filter for a screen reader`() {
    assertEquals(
        listOf("Rating", "Year", "Votes"),
        presetNameParts(ReferencePresets[2], resources).filterIsInstance<NamePart.Measure>().map {
          it.name
        },
    )
  }

  @Test
  fun `speaks a compact vote count in full`() {
    val votes =
        presetNameParts(Filters.Default.copy(minVotes = 50_000), resources)
            .filterIsInstance<NamePart.Measure>()
            .single()

    assertEquals("50K+", votes.value)
    assertEquals("Votes 50,000+", votes.spoken)
  }

  private fun written(filters: Filters): String =
      presetNameParts(filters, resources).joinToString(", ") { part ->
        when (part) {
          is NamePart.Words -> if (part.struck) "~~${part.text}~~" else part.text
          is NamePart.Measure -> "${IconNames.getValue(part.icon)} ${part.value}"
        }
      }

  private companion object {
    val IconNames =
        mapOf(
            FilterIcon.Rating to "[star]",
            FilterIcon.Year to "[calendar]",
            FilterIcon.Votes to "[people]",
        )
  }
}
