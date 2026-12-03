package com.rasmuskard.whatwatch.data

/** How many titles match some filters, and whether the server counted them or estimated. */
sealed interface MatchCount {
  val titles: Int

  data class Exact(override val titles: Int) : MatchCount

  data class Estimate(override val titles: Int) : MatchCount
}
