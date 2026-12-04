package com.rasmuskard.whatwatch.data

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.rasmuskard.whatwatch.R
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
 * and filters on, [label] is the name the app shows, and [icon] is the icon it shows beside it.
 */
@Serializable(with = GenreSerializer::class)
enum class Genre(val apiName: String, @StringRes val label: Int, @DrawableRes val icon: Int) {
  Action("Action", R.string.genre_action, R.drawable.ic_genre_action),
  Adventure("Adventure", R.string.genre_adventure, R.drawable.ic_genre_adventure),
  Animation("Animation", R.string.genre_animation, R.drawable.ic_genre_animation),
  Biography("Biography", R.string.genre_biography, R.drawable.ic_genre_biography),
  Comedy("Comedy", R.string.genre_comedy, R.drawable.ic_genre_comedy),
  Crime("Crime", R.string.genre_crime, R.drawable.ic_genre_crime),
  Documentary("Documentary", R.string.genre_documentary, R.drawable.ic_genre_documentary),
  Drama("Drama", R.string.genre_drama, R.drawable.ic_genre_drama),
  Family("Family", R.string.genre_family, R.drawable.ic_genre_family),
  Fantasy("Fantasy", R.string.genre_fantasy, R.drawable.ic_genre_fantasy),
  FilmNoir("Film-Noir", R.string.genre_film_noir, R.drawable.ic_genre_film_noir),
  GameShow("Game-Show", R.string.genre_game_show, R.drawable.ic_genre_game_show),
  History("History", R.string.genre_history, R.drawable.ic_genre_history),
  Horror("Horror", R.string.genre_horror, R.drawable.ic_genre_horror),
  Music("Music", R.string.genre_music, R.drawable.ic_genre_music),
  Musical("Musical", R.string.genre_musical, R.drawable.ic_genre_musical),
  Mystery("Mystery", R.string.genre_mystery, R.drawable.ic_genre_mystery),
  News("News", R.string.genre_news, R.drawable.ic_genre_news),
  RealityTv("Reality-TV", R.string.genre_reality_tv, R.drawable.ic_genre_reality_tv),
  Romance("Romance", R.string.genre_romance, R.drawable.ic_genre_romance),
  SciFi("Sci-Fi", R.string.genre_sci_fi, R.drawable.ic_genre_sci_fi),
  Short("Short", R.string.genre_short, R.drawable.ic_genre_short),
  Sport("Sport", R.string.genre_sport, R.drawable.ic_genre_sport),
  TalkShow("Talk-Show", R.string.genre_talk_show, R.drawable.ic_genre_talk_show),
  Thriller("Thriller", R.string.genre_thriller, R.drawable.ic_genre_thriller),
  War("War", R.string.genre_war, R.drawable.ic_genre_war),
  Western("Western", R.string.genre_western, R.drawable.ic_genre_western);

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
