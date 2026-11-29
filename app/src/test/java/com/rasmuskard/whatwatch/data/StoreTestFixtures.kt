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
        genres = mapOf("Drama" to GenreChoice.Included, "Horror" to GenreChoice.Excluded),
    )

val withOffGenre = mapOf("Drama" to GenreChoice.Off, "Horror" to GenreChoice.Excluded)
val withoutOffGenre = mapOf("Horror" to GenreChoice.Excluded)
