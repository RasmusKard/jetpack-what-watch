package com.rasmuskard.whatwatch.data

import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider

fun clearedPreferences(name: String): SharedPreferences =
    ApplicationProvider.getApplicationContext<Context>()
        .getSharedPreferences(name, Context.MODE_PRIVATE)
        .also { it.edit().clear().commit() }

val sampleFilters =
    Filters(
        kinds = TitleKinds.Shows,
        ratingTenths = Bounds(min = 62, max = 91),
        years = Bounds(min = 1970, max = 2005),
        minVotes = 50_000,
        genres = mapOf(Genre.Drama to GenreChoice.Included, Genre.Horror to GenreChoice.Excluded),
    )

/**
 * [Filters.Default] as JSON with [genres] as the stored genre choices, which may hold choices that
 * [Filters] itself no longer allows.
 */
fun storedDefaultFilters(genres: String): String =
    """{"kinds":"Movies","ratingTenths":{"min":70,"max":null},"years":{"min":1965,"max":null},""" +
        """"minVotes":10000,"genres":$genres}"""

/** Drama stored as off, as an older build did, and a genre this build does not know. */
const val STORED_OFF_AND_UNKNOWN_GENRES =
    """{"Drama":"Off","Horror":"Excluded","Not-A-Genre":"Included"}"""

/** What [STORED_OFF_AND_UNKNOWN_GENRES] reads as. */
val readableGenres = mapOf(Genre.Horror to GenreChoice.Excluded)
