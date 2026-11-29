package com.rasmuskard.whatwatch.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * The API's genres, in the order the genre picker lists them. [apiName] is the name the API sends
 * and filters on, which is also the name the app shows.
 */
@Serializable(with = GenreSerializer::class)
enum class Genre(val apiName: String) {
  Action("Action"),
  Adventure("Adventure"),
  Animation("Animation"),
  Biography("Biography"),
  Comedy("Comedy"),
  Crime("Crime"),
  Documentary("Documentary"),
  Drama("Drama"),
  Family("Family"),
  Fantasy("Fantasy"),
  FilmNoir("Film-Noir"),
  GameShow("Game-Show"),
  History("History"),
  Horror("Horror"),
  Music("Music"),
  Musical("Musical"),
  Mystery("Mystery"),
  News("News"),
  RealityTv("Reality-TV"),
  Romance("Romance"),
  SciFi("Sci-Fi"),
  Short("Short"),
  Sport("Sport"),
  TalkShow("Talk-Show"),
  Thriller("Thriller"),
  War("War"),
  Western("Western");

  companion object {
    private val byApiName = entries.associateBy { it.apiName }

    /** The genre the API calls [name], or null for a name this build does not know. */
    fun fromApiName(name: String): Genre? = byApiName[name]
  }
}

/** Writes a genre as its [Genre.apiName], and fails on a name this build does not know. */
internal object GenreSerializer : KSerializer<Genre> {
  override val descriptor: SerialDescriptor =
      PrimitiveSerialDescriptor("com.rasmuskard.whatwatch.data.Genre", PrimitiveKind.STRING)

  override fun serialize(encoder: Encoder, value: Genre) = encoder.encodeString(value.apiName)

  override fun deserialize(decoder: Decoder): Genre {
    val name = decoder.decodeString()
    return Genre.fromApiName(name) ?: throw SerializationException("Unknown genre: $name")
  }
}

/**
 * Reads a title's genres, leaving out any the API has added since this build, so a new genre does
 * not make the whole title unreadable.
 */
internal object KnownGenresSerializer : KSerializer<List<Genre>> {
  private val names = ListSerializer(String.serializer())

  override val descriptor: SerialDescriptor = names.descriptor

  override fun serialize(encoder: Encoder, value: List<Genre>) =
      names.serialize(encoder, value.map { it.apiName })

  override fun deserialize(decoder: Decoder): List<Genre> =
      names.deserialize(decoder).mapNotNull(Genre::fromApiName)
}

/**
 * Reads stored genre choices, leaving out genres this build does not know and genres an older build
 * stored as [GenreChoice.Off], so saved filters stay readable.
 */
internal object GenreChoicesSerializer : KSerializer<Map<Genre, GenreChoice>> {
  private val stored = MapSerializer(String.serializer(), GenreChoice.serializer())

  override val descriptor: SerialDescriptor = stored.descriptor

  override fun serialize(encoder: Encoder, value: Map<Genre, GenreChoice>) =
      stored.serialize(encoder, value.mapKeys { it.key.apiName })

  override fun deserialize(decoder: Decoder): Map<Genre, GenreChoice> =
      stored
          .deserialize(decoder)
          .filterValues { it != GenreChoice.Off }
          .mapNotNull { (name, choice) -> Genre.fromApiName(name)?.let { it to choice } }
          .toMap()
}
