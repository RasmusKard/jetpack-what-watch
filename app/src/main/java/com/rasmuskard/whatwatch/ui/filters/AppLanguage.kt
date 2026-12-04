package com.rasmuskard.whatwatch.ui.filters

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.os.LocaleListCompat
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.AppButton

enum class AppLanguage(val tag: String, @StringRes val ownName: Int) {
  English("en", R.string.language_english),
  Estonian("et", R.string.language_estonian),
}

/**
 * Names the language the app is not showing, in that language. A centre press switches the app to
 * it, which recreates the activity.
 */
@Composable
internal fun LanguageToggle(modifier: Modifier = Modifier) {
  val shown = stringResource(R.string.language_tag)
  val other = AppLanguage.entries.first { it.tag != shown }
  AppButton(
      stringResource(other.ownName),
      onClick = {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(other.tag))
      },
      modifier = modifier,
  )
}
