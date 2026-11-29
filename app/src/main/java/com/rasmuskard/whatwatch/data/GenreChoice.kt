package com.rasmuskard.whatwatch.data

import kotlinx.serialization.Serializable

@Serializable
enum class GenreChoice {
  Off,
  Included,
  Excluded;

  /** The choice a centre press moves to: off, included, excluded, then off again. */
  fun next(): GenreChoice =
      when (this) {
        Off -> Included
        Included -> Excluded
        Excluded -> Off
      }
}
