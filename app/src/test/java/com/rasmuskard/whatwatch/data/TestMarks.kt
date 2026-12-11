package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/**
 * A [MarksRepository] whose server writes run at once, each waiting for its answer from [titles].
 */
fun testMarks(
    titles: TitleRepository,
    watchlist: WatchlistStore = InMemoryWatchlistStore(),
): MarksRepository = MarksRepository(titles, watchlist, CoroutineScope(Dispatchers.Unconfined))
