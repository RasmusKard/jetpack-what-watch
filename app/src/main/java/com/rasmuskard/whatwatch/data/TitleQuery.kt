package com.rasmuskard.whatwatch.data

import java.math.BigDecimal
import okhttp3.HttpUrl

/** The titles endpoint under this base URL, filtered by [filters]. */
internal fun HttpUrl.titles(filters: Filters): HttpUrl =
    newBuilder().addPathSegment("title_full").addFilters(filters).build()

/** This titles URL without the titles [ids]. */
internal fun HttpUrl.excluding(ids: Set<TitleId>): HttpUrl =
    if (ids.isEmpty()) this
    else
        newBuilder()
            .addQueryParameter("tconst", ids.joinToString(",", "not.in.(", ")") { it.value })
            .build()

private fun HttpUrl.Builder.addFilters(filters: Filters) = apply {
  when (filters.kinds) {
    TitleKinds.Movies -> addQueryParameter("titleType", "not.in.$SHOW_TYPES")
    TitleKinds.Shows -> addQueryParameter("titleType", "in.$SHOW_TYPES")
    TitleKinds.Both -> Unit
  }
  addBounds("averageRating", filters.ratingTenths) {
    BigDecimal.valueOf(it.toLong(), 1).toPlainString()
  }
  addBounds("startYear", filters.years, Int::toString)
  if (filters.minVotes > 0) addQueryParameter("numVotes", "gte.${filters.minVotes}")
  addGenres("ov", filters.genres, GenreChoice.Included)
  addGenres("not.ov", filters.genres, GenreChoice.Excluded)
}

private fun HttpUrl.Builder.addBounds(column: String, bounds: Bounds, text: (Int) -> String) {
  bounds.min?.let { addQueryParameter(column, "gte.${text(it)}") }
  bounds.max?.let { addQueryParameter(column, "lte.${text(it)}") }
}

private fun HttpUrl.Builder.addGenres(
    operator: String,
    genres: Map<Genre, GenreChoice>,
    choice: GenreChoice,
) {
  val chosen = genres.filterValues { it == choice }.keys
  if (chosen.isNotEmpty()) {
    addQueryParameter("genres", chosen.joinToString(",", "$operator.{", "}") { it.apiName })
  }
}

private const val SHOW_TYPES = "(tvSeries,tvMiniSeries)"
