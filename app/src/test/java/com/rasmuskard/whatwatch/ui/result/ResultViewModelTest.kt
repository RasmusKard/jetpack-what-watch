package com.rasmuskard.whatwatch.ui.result

import com.rasmuskard.whatwatch.MainDispatcherRule
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.BatchRequest
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.InMemoryWatchlistStore
import com.rasmuskard.whatwatch.data.Mark
import com.rasmuskard.whatwatch.data.Marks
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.data.fakeTitle
import com.rasmuskard.whatwatch.data.testMarks
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ResultViewModelTest {
  @get:Rule val mainDispatcherRule = MainDispatcherRule()

  private val repository = FakeTitleRepository()
  private val filters = Filters.Default.copy(kinds = TitleKinds.Movies, minVotes = 0)
  private val plexA = "https://watch.plex.tv/movie/a"
  private val trailerA = "https://www.youtube.com/watch?v=a"

  @Test
  fun `loads until the first batch arrives, then shows its first title`() {
    val viewModel = ResultViewModel(filters, repository, testMarks(repository))
    assertEquals(ResultPage.Loading, viewModel.uiState.value.page)

    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA), fakeTitle(2))))

    assertEquals(
        ResultPage.Showing(fakeTitle(1, plexUrl = plexA), plexA, trailerUrl = null),
        viewModel.uiState.value.page,
    )
    assertEquals(listOf(BatchRequest(filters, emptySet())), repository.batchRequests)
  }

  @Test
  fun `roll again serves the batch in order, then fetches the next batch without them`() {
    val first = List(3) { fakeTitle(it, plexUrl = "https://watch.plex.tv/movie/$it") }
    val second = List(2) { fakeTitle(10 + it, plexUrl = plexA) }
    repository.respond(ApiResult.Success(first))
    repository.respond(ApiResult.Success(second))
    val viewModel = ResultViewModel(filters, repository, testMarks(repository))

    val shown =
        List(4) {
          if (it > 0) viewModel.rollAgain()
          shownTitle(viewModel)
        }

    assertEquals((first + second.take(1)).map { it.id }, shown)
    assertEquals(
        listOf(
            BatchRequest(filters, emptySet()),
            BatchRequest(filters, setOf("tt0", "tt1", "tt2").map(::TitleId).toSet()),
        ),
        repository.batchRequests,
    )
  }

  @Test
  fun `a new session leaves out none of the titles an earlier one showed`() {
    viewModelWithBatch(3).rollAgain()

    repository.respond(ApiResult.Success(List(2) { fakeTitle(it, plexUrl = plexA) }))
    val next = ResultViewModel(filters, repository, testMarks(repository))

    assertEquals(TitleId("tt0"), shownTitle(next))
    assertEquals(BatchRequest(filters, emptySet()), repository.batchRequests.last())
  }

  @Test
  fun `asks for no more batches once 1000 titles are shown`() {
    val viewModel = viewModelWithBatch(1000)
    repeat(999) { viewModel.rollAgain() }
    assertEquals(TitleId("tt999"), shownTitle(viewModel))
    assertEquals(1, repository.batchRequests.size)

    viewModel.rollAgain()

    assertEquals(ResultPage.SessionFull, viewModel.uiState.value.page)
    assertEquals(1, repository.batchRequests.size)
  }

  @Test
  fun `an empty batch is NoMatch`() {
    repository.respond(ApiResult.Success(emptyList()))

    assertEquals(
        ResultPage.NoMatch,
        ResultViewModel(filters, repository, testMarks(repository)).uiState.value.page,
    )
  }

  @Test
  fun `a failed batch is Failed, and roll again retries`() {
    repository.respond(ApiResult.Failure(ApiError.Unreachable))
    val viewModel = ResultViewModel(filters, repository, testMarks(repository))
    assertEquals(ResultPage.Failed(ApiError.Unreachable), viewModel.uiState.value.page)

    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA))))
    viewModel.rollAgain()

    assertEquals(TitleId("tt1"), shownTitle(viewModel))
  }

  @Test
  fun `a title with a stored Plex link asks Plex nothing`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA))))

    ResultViewModel(filters, repository, testMarks(repository))

    assertEquals(emptyList<TitleId>(), repository.plexRequests)
  }

  @Test
  fun `looks up the Plex links of the shown title and the next one only`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1), fakeTitle(2), fakeTitle(3))))
    val viewModel = ResultViewModel(filters, repository, testMarks(repository))

    assertEquals(
        ResultPage.Showing(fakeTitle(1), plexUrl = null, trailerUrl = null),
        viewModel.uiState.value.page,
    )
    assertEquals(listOf(TitleId("tt1"), TitleId("tt2")), repository.plexRequests)

    repository.respondPlex(TitleId("tt1"), ApiResult.Success(plexA))

    assertEquals(
        ResultPage.Showing(fakeTitle(1), plexA, trailerUrl = null),
        viewModel.uiState.value.page,
    )
    assertEquals(listOf(TitleId("tt1"), TitleId("tt2")), repository.plexRequests)
  }

  @Test
  fun `roll again shows the links found for the next title before the roll`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1), fakeTitle(2), fakeTitle(3))))
    val viewModel = ResultViewModel(filters, repository, testMarks(repository))
    repository.respondPlex(TitleId("tt2"), ApiResult.Success(plexA))
    repository.respondTrailer(TitleId("tt2"), ApiResult.Success(trailerA))

    viewModel.rollAgain()

    assertEquals(ResultPage.Showing(fakeTitle(2), plexA, trailerA), viewModel.uiState.value.page)
    assertEquals(listOf(TitleId("tt1"), TitleId("tt2"), TitleId("tt3")), repository.plexRequests)
  }

  @Test
  fun `no Plex link, a rate limit or a failed lookup each give no Plex button`() {
    val answers =
        listOf(
            ApiResult.Success(null),
            ApiResult.Failure(ApiError.RateLimited),
            ApiResult.Failure(ApiError.Unreachable),
        )
    repository.respond(ApiResult.Success(List(answers.size) { fakeTitle(it) }))
    val viewModel = ResultViewModel(filters, repository, testMarks(repository))

    answers.forEachIndexed { index, answer ->
      if (index > 0) viewModel.rollAgain()
      repository.respondPlex(TitleId("tt$index"), answer)
      assertEquals(
          ResultPage.Showing(fakeTitle(index), plexUrl = null, trailerUrl = null),
          viewModel.uiState.value.page,
      )
    }
  }

  @Test
  fun `a Plex link found after roll again lands on its own title only`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1), fakeTitle(2, plexUrl = plexA))))
    val viewModel = ResultViewModel(filters, repository, testMarks(repository))
    val late = "https://watch.plex.tv/movie/late"

    viewModel.rollAgain()
    repository.respondPlex(TitleId("tt1"), ApiResult.Success(late))

    assertEquals(
        ResultPage.Showing(fakeTitle(2, plexUrl = plexA), plexA, trailerUrl = null),
        viewModel.uiState.value.page,
    )
    viewModel.step(-1)
    assertEquals(
        ResultPage.Showing(fakeTitle(1), late, trailerUrl = null),
        viewModel.uiState.value.page,
    )
  }

  @Test
  fun `a title with a stored trailer link shows it and asks for none`() {
    val title = fakeTitle(1, trailerUrl = trailerA)
    repository.respond(ApiResult.Success(listOf(title)))

    val viewModel = ResultViewModel(filters, repository, testMarks(repository))

    assertEquals(ResultPage.Showing(title, plexUrl = null, trailerA), viewModel.uiState.value.page)
    assertEquals(emptyList<TitleId>(), repository.trailerRequests)
  }

  @Test
  fun `looks up the trailers of the shown title and the next one, and shows them once found`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA), fakeTitle(2))))
    val viewModel = ResultViewModel(filters, repository, testMarks(repository))
    assertEquals(listOf(TitleId("tt1"), TitleId("tt2")), repository.trailerRequests)

    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerA))

    assertEquals(
        ResultPage.Showing(fakeTitle(1, plexUrl = plexA), plexA, trailerA),
        viewModel.uiState.value.page,
    )
  }

  @Test
  fun `no trailer or a failed lookup gives no trailer`() {
    val answers = listOf(ApiResult.Success(null), ApiResult.Failure(ApiError.RateLimited))
    repository.respond(ApiResult.Success(List(answers.size) { fakeTitle(it, plexUrl = plexA) }))
    val viewModel = ResultViewModel(filters, repository, testMarks(repository))

    answers.forEachIndexed { index, answer ->
      if (index > 0) viewModel.rollAgain()
      repository.respondTrailer(TitleId("tt$index"), answer)
      assertEquals(
          ResultPage.Showing(fakeTitle(index, plexUrl = plexA), plexA, trailerUrl = null),
          viewModel.uiState.value.page,
      )
    }
  }

  @Test
  fun `keeps both links when the Plex and trailer lookups land in either order`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1), fakeTitle(2))))
    val viewModel = ResultViewModel(filters, repository, testMarks(repository))

    repository.respondPlex(TitleId("tt1"), ApiResult.Success(plexA))
    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerA))
    assertEquals(ResultPage.Showing(fakeTitle(1), plexA, trailerA), viewModel.uiState.value.page)

    viewModel.rollAgain()
    repository.respondTrailer(TitleId("tt2"), ApiResult.Success(trailerA))
    repository.respondPlex(TitleId("tt2"), ApiResult.Success(plexA))
    assertEquals(ResultPage.Showing(fakeTitle(2), plexA, trailerA), viewModel.uiState.value.page)
  }

  @Test
  fun `a trailer found after roll again lands on its own title only`() {
    repository.respond(
        ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA), fakeTitle(2, plexUrl = plexA))),
    )
    val viewModel = ResultViewModel(filters, repository, testMarks(repository))

    viewModel.rollAgain()
    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerA))

    assertEquals(
        ResultPage.Showing(fakeTitle(2, plexUrl = plexA), plexA, trailerUrl = null),
        viewModel.uiState.value.page,
    )
    assertEquals(listOf(TitleId("tt1"), TitleId("tt2")), repository.trailerRequests)
    viewModel.step(-1)
    assertEquals(
        ResultPage.Showing(fakeTitle(1, plexUrl = plexA), plexA, trailerA),
        viewModel.uiState.value.page,
    )
  }

  @Test
  fun `a second roll while the next batch loads is ignored`() {
    val viewModel = viewModelWithBatch(1)

    viewModel.rollAgain()
    viewModel.rollAgain()
    repository.respond(ApiResult.Success(List(3) { fakeTitle(it + 1, plexUrl = plexA) }))

    assertEquals(TitleId("tt1"), shownTitle(viewModel))
    assertEquals(2, repository.batchRequests.size)

    viewModel.rollAgain()

    assertEquals(TitleId("tt2"), shownTitle(viewModel))
    assertEquals(2, repository.batchRequests.size)
  }

  @Test
  fun `steps back and forward through every roll, stopping at both ends`() {
    val viewModel = viewModelWithBatch(4)
    viewModel.rollAgain()
    viewModel.rollAgain()

    val back = List(3) { viewModel.step(-1).let { shownTitle(viewModel) } }
    val forward = List(3) { viewModel.step(1).let { shownTitle(viewModel) } }

    assertEquals(listOf("tt1", "tt0", "tt0").map(::TitleId), back)
    assertEquals(listOf("tt1", "tt2", "tt2").map(::TitleId), forward)
    assertEquals(1, repository.batchRequests.size)
  }

  @Test
  fun `says whether there are rolls before and after the shown one`() {
    val viewModel = viewModelWithBatch(2)
    val ends = { viewModel.uiState.value.let { it.hasPrevious to it.hasNext } }
    assertEquals(false to false, ends())

    viewModel.rollAgain()
    assertEquals(true to false, ends())

    viewModel.step(-1)
    assertEquals(false to true, ends())
  }

  @Test
  fun `roll again after stepping back adds the new title at the end and shows it`() {
    val viewModel = viewModelWithBatch(3)
    viewModel.rollAgain()
    viewModel.step(-1)

    viewModel.rollAgain()

    assertEquals(TitleId("tt2"), shownTitle(viewModel))
    viewModel.step(-1)
    assertEquals(TitleId("tt1"), shownTitle(viewModel))
    viewModel.step(-1)
    assertEquals(TitleId("tt0"), shownTitle(viewModel))
  }

  @Test
  fun `fetches the next batch as the last title of a batch shows, so the next roll needs no load`() {
    val viewModel = viewModelWithBatch(1)
    assertEquals(
        listOf(BatchRequest(filters, emptySet()), BatchRequest(filters, setOf(TitleId("tt0")))),
        repository.batchRequests,
    )

    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA))))
    viewModel.rollAgain()

    assertEquals(TitleId("tt1"), shownTitle(viewModel))
  }

  @Test
  fun `after a failed refill, roll again fetches, and its failure can be left and replaced`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(0, plexUrl = plexA))))
    repository.respond(ApiResult.Failure(ApiError.Unreachable))
    val viewModel = ResultViewModel(filters, repository, testMarks(repository))
    viewModel.rollAgain()
    assertEquals(ResultPage.Loading, viewModel.uiState.value.page)
    assertEquals(3, repository.batchRequests.size)

    repository.respond(ApiResult.Failure(ApiError.Unreachable))
    assertEquals(ResultPage.Failed(ApiError.Unreachable), viewModel.uiState.value.page)

    viewModel.step(-1)
    assertEquals(TitleId("tt0"), shownTitle(viewModel))

    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA))))
    viewModel.rollAgain()
    assertEquals(TitleId("tt1"), shownTitle(viewModel))
    viewModel.step(-1)
    assertEquals(TitleId("tt0"), shownTitle(viewModel))
    assertEquals(false, viewModel.uiState.value.hasPrevious)
  }

  @Test
  fun `a roll that lands while stepped back leaves the earlier title on screen`() {
    val viewModel = viewModelWithBatch(1)
    viewModel.rollAgain()
    viewModel.step(-1)

    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA))))

    assertEquals(TitleId("tt0"), shownTitle(viewModel))
    viewModel.step(1)
    assertEquals(TitleId("tt1"), shownTitle(viewModel))
  }

  @Test
  fun `roll again while stepped back during a roll shows that roll without starting another`() {
    val viewModel = viewModelWithBatch(1)
    viewModel.rollAgain()
    viewModel.step(-1)

    viewModel.rollAgain()
    assertEquals(ResultPage.Loading, viewModel.uiState.value.page)
    repository.respond(ApiResult.Success(List(2) { fakeTitle(it + 1, plexUrl = plexA) }))

    assertEquals(TitleId("tt1"), shownTitle(viewModel))
    assertEquals(2, repository.batchRequests.size)
  }

  private fun viewModelWithBatch(size: Int): ResultViewModel {
    repository.respond(ApiResult.Success(List(size) { fakeTitle(it, plexUrl = plexA) }))
    return ResultViewModel(filters, repository, testMarks(repository))
  }

  @Test
  fun `offers the poster of the title the next roll shows`() {
    val poster = { index: Int -> "https://image.tmdb.org/t/p/w500/$index.jpg" }
    repository.respond(
        ApiResult.Success(List(2) { fakeTitle(it, plexUrl = plexA).copy(posterUrl = poster(it)) }),
    )
    val viewModel = ResultViewModel(filters, repository, testMarks(repository))
    assertEquals(poster(1), viewModel.uiState.value.upcomingPosterUrl)

    viewModel.rollAgain()

    assertEquals(null, viewModel.uiState.value.upcomingPosterUrl)
  }

  @Test
  fun `shows the marks the repository holds, and a later roll keeps them`() {
    val marks = testMarks(repository, InMemoryWatchlistStore(listOf(TitleId("tt1"))))
    repository.respond(ApiResult.Success(listOf(fakeTitle(2))))
    val viewModel = ResultViewModel(filters, repository, marks)
    assertEquals(Marks(watchlist = listOf(TitleId("tt1"))), viewModel.uiState.value.marks)

    viewModel.toggle(Mark.Watchlist, TitleId("tt2"))
    viewModel.toggle(Mark.NotSuggested, TitleId("tt2"))

    val expected =
        Marks(
            watchlist = listOf(TitleId("tt2"), TitleId("tt1")),
            notSuggested = listOf(TitleId("tt2")),
        )
    assertEquals(expected, viewModel.uiState.value.marks)
    assertEquals(listOf(TitleId("tt2") to true), repository.writeRequests)
    repository.respond(ApiResult.Success(listOf(fakeTitle(3))))
    assertEquals(expected, ResultViewModel(filters, repository, marks).uiState.value.marks)
  }

  private fun shownTitle(viewModel: ResultViewModel): TitleId {
    val state = viewModel.uiState.value.page
    check(state is ResultPage.Showing) { "Expected a shown title, got $state" }
    return state.title.id
  }
}
