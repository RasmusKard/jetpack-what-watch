package com.rasmuskard.whatwatch.ui.settings

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.ChoiceRows
import com.rasmuskard.whatwatch.ui.component.Choices

/** Choosing another language recreates the activity. */
@Composable
internal fun LanguageChoices() {
  val shown = stringResource(R.string.language_tag)
  ChoiceRows(
      Choices(
          AppLanguage.entries,
          AppLanguage.entries.firstOrNull { it.tag == shown } ?: AppLanguage.English,
      ) {
        stringResource(it.ownName)
      },
      onChoose = { language ->
        if (language.tag != shown) {
          AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
        }
      },
      modifier = Modifier.widthIn(max = LanguageWidth),
  )
}

private val LanguageWidth = 400.dp

private enum class AppLanguage(val tag: String, @StringRes val ownName: Int) {
  English("en", R.string.language_english),
  Estonian("et", R.string.language_estonian),
}
