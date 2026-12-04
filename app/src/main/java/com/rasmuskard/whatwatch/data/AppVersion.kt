package com.rasmuskard.whatwatch.data

data class AppVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<AppVersion> {
  override fun compareTo(other: AppVersion): Int =
      compareValuesBy(this, other, AppVersion::major, AppVersion::minor, AppVersion::patch)

  override fun toString() = "$major.$minor.$patch"

  companion object {
    /** Parses `X.Y.Z` or `vX.Y.Z`, each part 0 to 999; null for anything else. */
    fun parse(text: String): AppVersion? {
      val (major, minor, patch) =
          VersionPattern.matchEntire(text)?.destructured?.toList()?.map(String::toInt)
              ?: return null
      return AppVersion(major, minor, patch)
    }
  }
}

private val VersionPattern = Regex("""v?(\d{1,3})\.(\d{1,3})\.(\d{1,3})""")
