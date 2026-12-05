package com.rasmuskard.whatwatch.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** An IMDb title id such as `tt0041116`. Throws [IllegalArgumentException] for any other form. */
@Serializable
@JvmInline
value class TitleId(val value: String) {
  init {
    require(value.matches(titleIdPattern)) { "Not an IMDb title id: $value" }
  }
}

private val titleIdPattern = Regex("tt\\d+")

@Serializable
enum class TitleType {
  @SerialName("movie") Movie,
  @SerialName("tvSeries") TvSeries,
  @SerialName("tvMovie") TvMovie,
  @SerialName("tvMiniSeries") TvMiniSeries,
  @SerialName("tvSpecial") TvSpecial,
}

@Serializable
data class Title(
    @SerialName("tconst") val id: TitleId,
    @SerialName("primaryTitle") val name: String,
    @SerialName("titleType") val type: TitleType,
    @SerialName("startYear") val year: Int,
    val runtimeMinutes: Int?,
    @SerialName("averageRating") val rating: Double,
    @SerialName("numVotes") val votes: Int,
    @Serializable(with = KnownGenresSerializer::class) val genres: List<Genre>,
    val plot: String?,
    val posterUrl: String?,
    val plexUrl: String?,
    val trailerUrl: String? = null,
)
