package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

fun testMarks(
    titles: TitleRepository,
    watchlist: WatchlistStore = InMemoryWatchlistStore(),
): MarksRepository = MarksRepository(titles, watchlist, CoroutineScope(Dispatchers.Unconfined))
