package com.rasmuskard.whatwatch.ui.filters

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.core.os.LocaleListCompat
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.ChoicePanel
import com.rasmuskard.whatwatch.ui.component.Choices
import com.rasmuskard.whatwatch.ui.component.DialogLauncher
import com.rasmuskard.whatwatch.ui.component.IconOnlyButton
import com.rasmuskard.whatwatch.ui.component.rememberDialogLauncher

@Composable
internal fun SettingsButton(modifier: Modifier = Modifier) {
  val dialog = rememberDialogLauncher()
  IconOnlyButton(
      R.drawable.ic_settings,
      stringResource(R.string.settings),
      dialog::open,
      modifier.focusRequester(dialog.returnFocus),
  )
  if (dialog.isOpen) SettingsPanel(dialog)
}

/** Choosing another language recreates the activity. */
@Composable
private fun SettingsPanel(panel: DialogLauncher) {
  val shown = stringResource(R.string.language_tag)
  ChoicePanel(
      title = stringResource(R.string.settings),
      icon = R.drawable.ic_settings,
      choices =
          Choices(
              AppLanguage.entries,
              AppLanguage.entries.firstOrNull { it.tag == shown } ?: AppLanguage.English,
              stringResource(R.string.settings_language),
          ) {
            stringResource(it.ownName)
          },
      onChoose = { language ->
        if (language.tag != shown) {
          AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
        }
      },
      panel = panel,
  )
}
