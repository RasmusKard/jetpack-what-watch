package com.rasmuskard.whatwatch.ui.result

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.SavedTitles
import com.rasmuskard.whatwatch.data.Title

/** The marks the viewer has put on the title on show. */
internal data class TitleMarks(val watchlisted: Boolean, val notSuggested: Boolean)

internal fun SavedTitles.marksOf(title: Title) =
    TitleMarks(
        watchlisted = watchlist.any { it.id == title.id },
        notSuggested = notSuggested.any { it.id == title.id },
    )

/** Which round button has focus, so [ButtonCaption] can name it. */
internal sealed interface ButtonName {
  data class Link(val link: ResultLink) : ButtonName

  data object Watchlist : ButtonName

  data object DontSuggest : ButtonName
}

@StringRes
internal fun ButtonName.label(marks: TitleMarks): Int =
    when (this) {
      is ButtonName.Link -> link.label
      ButtonName.Watchlist ->
          if (marks.watchlisted) R.string.result_on_watchlist else R.string.result_add_to_watchlist
      ButtonName.DontSuggest ->
          if (marks.notSuggested) R.string.result_not_suggested else R.string.result_dont_suggest
    }

@DrawableRes
internal fun ButtonName.icon(marks: TitleMarks): Int =
    when (this) {
      is ButtonName.Link -> link.icon
      ButtonName.Watchlist ->
          if (marks.watchlisted) R.drawable.ic_bookmark_added else R.drawable.ic_bookmark_add
      ButtonName.DontSuggest ->
          if (marks.notSuggested) R.drawable.ic_eye_off_filled else R.drawable.ic_eye_off
    }

/** One line naming the focused round button, kept the same height while it names none. */
@Composable
internal fun ButtonCaption(@StringRes label: Int?) {
  val style = MaterialTheme.typography.titleMedium
  Box(Modifier.heightIn(min = with(LocalDensity.current) { style.lineHeight.toDp() })) {
    if (label != null) {
      Text(
          stringResource(label),
          style = style,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
      )
    }
  }
}
