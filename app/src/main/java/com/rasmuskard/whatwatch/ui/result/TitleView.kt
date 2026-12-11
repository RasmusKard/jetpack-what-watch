package com.rasmuskard.whatwatch.ui.result

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.ui.component.Poster
import com.rasmuskard.whatwatch.ui.component.RoundIconButton
import com.rasmuskard.whatwatch.ui.component.TitleText
import com.rasmuskard.whatwatch.ui.openUrl
import com.rasmuskard.whatwatch.ui.theme.Spacing
import com.rasmuskard.whatwatch.ui.trailer.LocalWarmPlayer
import com.rasmuskard.whatwatch.ui.trailer.Trailer
import com.rasmuskard.whatwatch.ui.trailer.youtubeVideoId
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

data class TitleActions(
    val onOpenLink: (ResultLink, url: String, Title) -> Unit,
    val onToggleWatchlist: (Title) -> Unit,
    val onToggleNotSuggested: (Title) -> Unit,
)

/**
 * The poster and details of [page] above its buttons: [lead], then a button per link, then the
 * watchlist and Don't suggest again toggles. Focus starts on the button of the link [links] last
 * opened when it shows one, otherwise on [lead], or on the first button when there is no [lead].
 * Under the buttons a caption names the focused one, above [footer], which a note that Plex did not
 * open replaces.
 */
@Composable
internal fun TitleView(
    page: ResultPage.Showing,
    marks: TitleMarks,
    links: LinkStatus,
    actions: TitleActions,
    lead: (@Composable (Modifier) -> Unit)? = null,
    footer: @Composable () -> Unit = {},
) {
  val title = page.title
  var named by remember { mutableStateOf<ButtonName?>(null) }
  PageLayout(
      poster = {
        Poster(title.posterUrl, stringResource(R.string.result_poster, title.name))
      },
      details = { TitleText(title, Modifier.weight(1f, fill = false)) },
      buttons = {
        val shownLinks =
            listOfNotNull(
                page.trailerUrl?.let { ResultLink.Trailer to it },
                page.plexUrl?.let { ResultLink.Plex to it },
            )
        val focused = firstFocus(shownLinks.map { it.first }, links.opened, hasLead = lead != null)
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
        fun Modifier.naming(name: ButtonName?) =
            (if (name == focused) focusRequester(focusRequester) else this).onFocusChanged {
              if (it.isFocused) named = name
            }
        lead?.invoke(Modifier.naming(null))
        shownLinks.forEach { (link, url) ->
          key(link) {
            RoundIconButton(
                link.icon,
                stringResource(link.label),
                onClick = { actions.onOpenLink(link, url, title) },
                modifier = Modifier.naming(ButtonName.Link(link)),
                tint = link.tint,
            )
          }
        }
        RoundIconButton(
            if (marks.watchlisted) R.drawable.ic_bookmark_added else R.drawable.ic_bookmark_add,
            stringResource(ButtonName.Watchlist.label(marks)),
            onClick = { actions.onToggleWatchlist(title) },
            modifier = Modifier.naming(ButtonName.Watchlist),
        )
        RoundIconButton(
            if (marks.notSuggested) R.drawable.ic_eye_off_filled else R.drawable.ic_eye_off,
            stringResource(ButtonName.DontSuggest.label(marks)),
            onClick = { actions.onToggleNotSuggested(title) },
            modifier = Modifier.naming(ButtonName.DontSuggest),
        )
      },
      history = { Caption(named?.label(marks), links.plexFailed, footer) },
  )
}

/** The button that takes focus first, where null is the lead button. */
private fun firstFocus(shown: List<ResultLink>, opened: ResultLink?, hasLead: Boolean) =
    when {
      opened != null && opened in shown -> ButtonName.Link(opened)
      hasLead -> null
      else -> shown.firstOrNull()?.let(ButtonName::Link) ?: ButtonName.Watchlist
    }

@Composable
private fun Caption(@StringRes label: Int?, plexFailed: Boolean, footer: @Composable () -> Unit) {
  Column {
    ButtonCaption(label)
    Spacer(Modifier.height(Spacing.xs))
    if (plexFailed) {
      Text(
          stringResource(R.string.result_no_plex_app),
          modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
          style = MaterialTheme.typography.labelMedium,
      )
    } else {
      footer()
    }
  }
}

/** The link last opened from a title, and whether Plex failed to open. */
data class LinkStatus(val opened: ResultLink? = null, val plexFailed: Boolean = false)

internal class LinkOpener(
    val status: LinkStatus,
    val open: (ResultLink, url: String, Title) -> Unit,
)

/**
 * Opens trailers through [onWatchTrailer] and Plex links in another app, forgetting both when [key]
 * changes. While [trailerUrl] is on screen, its video is loaded ahead in the warm player.
 */
@Composable
internal fun rememberLinkOpener(
    key: Any,
    trailerUrl: String?,
    onWatchTrailer: (Trailer) -> Unit,
): LinkOpener {
  val context = LocalContext.current
  var plexFailed by remember(key) { mutableStateOf(false) }
  var openedLink by rememberSaveable(key) { mutableStateOf<ResultLink?>(null) }
  val warmPlayer = LocalWarmPlayer.current
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  LaunchedEffect(warmPlayer, trailerUrl) {
    val videoId = trailerUrl?.let(::youtubeVideoId)
    if (warmPlayer == null || videoId == null) return@LaunchedEffect
    delay(TrailerWarmDelay)
    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { warmPlayer.prepare(videoId) }
  }
  return LinkOpener(LinkStatus(openedLink, plexFailed)) { link, url, title ->
    openedLink = link
    when (link) {
      ResultLink.Trailer -> onWatchTrailer(Trailer(url, title.name, title.year))
      ResultLink.Plex -> plexFailed = !context.openUrl(url)
    }
  }
}

private val TrailerWarmDelay = 500.milliseconds
