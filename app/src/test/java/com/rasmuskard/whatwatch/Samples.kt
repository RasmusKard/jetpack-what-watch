package com.rasmuskard.whatwatch

import com.rasmuskard.whatwatch.ui.filters.PanelActions
import com.rasmuskard.whatwatch.ui.result.ResultActions
import com.rasmuskard.whatwatch.ui.result.TitleActions
import com.rasmuskard.whatwatch.ui.settings.SavedLists

/** [demoTitles] with every field filled, a trailer link included. */
internal val sampleTitles = demoTitles.map {
  it.copy(trailerUrl = "https://www.youtube.com/watch?v=${it.id.value}")
}

internal val sampleLists =
    SavedLists.Loaded(watchlist = sampleTitles, notSuggested = sampleTitles.take(1))

internal val noTitleActions = TitleActions({ _, _, _ -> }, {}, {})

internal val noResultActions = ResultActions({}, {}, {}, {}, noTitleActions)

internal val noPanelActions = PanelActions({}, {}, {}, {}, {})
