package com.rasmuskard.whatwatch.ui.filters

import androidx.annotation.StringRes
import com.rasmuskard.whatwatch.R

enum class AppLanguage(val tag: String, @StringRes val ownName: Int) {
  English("en", R.string.language_english),
  Estonian("et", R.string.language_estonian),
}
