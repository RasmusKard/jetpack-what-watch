package com.rasmuskard.whatwatch.ui.result

import com.rasmuskard.whatwatch.MainDispatcherRule
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.data.fakeTitle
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
    val viewModel = ResultViewModel(filters, repository)
    assertEquals(ResultPage.Loading, viewModel.uiState.value.page)

    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA), fakeTitle(2))))

    assertEquals(
        ResultPage.Showing(fakeTitle(1, plexUrl = plexA), plexA, trailerUrl = null),
        viewModel.uiState.value.page,
    )
    assertEquals(listOf(filters), repository.batchRequests)
  }

  @Test
  fun `roll again serves the batch in order, then fetches the next batch`() {
    val first = List(3) { fakeTitle(it, plexUrl = "https://watch.plex.tv/movie/$it") }
    val second = listOf(fakeTitle(10, plexUrl = plexA))
    repository.respond(ApiResult.Success(first))
    repository.respond(ApiResult.Success(second))
    val viewModel = ResultViewModel(filters, repository)

    val shown =
        List(4) {
          if (it > 0) viewModel.rollAgain()
          shownTitle(viewModel)
        }

    assertEquals((first + second).map { it.id }, shown)
    assertEquals(listOf(filters, filters), repository.batchRequests)
  }

  @Test
  fun `records each shown title once, in the order shown`() {
    repository.respond(
        ApiResult.Success(List(3) { fakeTitle(it, plexUrl = "https://watch.plex.tv/movie/$it") }),
    )
    val viewModel = ResultViewModel(filters, repository)

    viewModel.rollAgain()
    viewModel.rollAgain()

    assertEquals(
        listOf(TitleId("tt0"), TitleId("tt1"), TitleId("tt2")),
        repository.seenRequests,
    )
  }

  @Test
  fun `a repeated title is recorded and shown again, leaving exclusion to the server`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA))))
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA))))
    val viewModel = ResultViewModel(filters, repository)

    viewModel.rollAgain()

    assertEquals(TitleId("tt1"), shownTitle(viewModel))
    assertEquals(listOf(TitleId("tt1"), TitleId("tt1")), repository.seenRequests)
  }

  @Test
  fun `a failed recording is Failed with no link lookups and no shown title`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1))))
    repository.respondSeen(ApiResult.Failure(ApiError.RateLimited))

    val viewModel = ResultViewModel(filters, repository)

    assertEquals(ResultPage.Failed(ApiError.RateLimited), viewModel.uiState.value.page)
    assertEquals(listOf(TitleId("tt1")), repository.seenRequests)
    assertEquals(emptyList<TitleId>(), repository.plexRequests)
    assertEquals(emptyList<TitleId>(), repository.trailerRequests)
  }

  @Test
  fun `an empty batch is NoMatch`() {
    repository.respond(ApiResult.Success(emptyList()))

    assertEquals(ResultPage.NoMatch, ResultViewModel(filters, repository).uiState.value.page)
  }

  @Test
  fun `a failed batch is Failed, and roll again retries`() {
    repository.respond(ApiResult.Failure(ApiError.Unreachable))
    val viewModel = ResultViewModel(filters, repository)
    assertEquals(ResultPage.Failed(ApiError.Unreachable), viewModel.uiState.value.page)

    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA))))
    viewModel.rollAgain()

    assertEquals(TitleId("tt1"), shownTitle(viewModel))
  }

  @Test
  fun `a title with a stored Plex link asks Plex nothing`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA))))

    ResultViewModel(filters, repository)

    assertEquals(emptyList<TitleId>(), repository.plexRequests)
  }

  @Test
  fun `a title without a Plex link looks one up for the shown title only`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1), fakeTitle(2), fakeTitle(3))))
    val viewModel = ResultViewModel(filters, repository)

    assertEquals(
        ResultPage.Showing(fakeTitle(1), plexUrl = null, trailerUrl = null),
        viewModel.uiState.value.page,
    )
    assertEquals(listOf(TitleId("tt1")), repository.plexRequests)

    repository.respondPlex(ApiResult.Success(plexA))

    assertEquals(
        ResultPage.Showing(fakeTitle(1), plexA, trailerUrl = null),
        viewModel.uiState.value.page,
    )
    assertEquals(listOf(TitleId("tt1")), repository.plexRequests)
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
    val viewModel = ResultViewModel(filters, repository)

    answers.forEachIndexed { index, answer ->
      if (index > 0) viewModel.rollAgain()
      repository.respondPlex(answer)
      assertEquals(
          ResultPage.Showing(fakeTitle(index), plexUrl = null, trailerUrl = null),
          viewModel.uiState.value.page,
      )
    }
  }

  @Test
  fun `a Plex link found after roll again lands on its own title only`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1), fakeTitle(2, plexUrl = plexA))))
    val viewModel = ResultViewModel(filters, repository)
    val late = "https://watch.plex.tv/movie/late"

    viewModel.rollAgain()
    repository.respondPlex(ApiResult.Success(late))

    assertEquals(
        ResultPage.Showing(fakeTitle(2, plexUrl = plexA), plexA, trailerUrl = null),
        viewModel.uiState.value.page,
    )
    viewModel.showPrevious()
    assertEquals(
        ResultPage.Showing(fakeTitle(1), late, trailerUrl = null),
        viewModel.uiState.value.page,
    )
  }

  @Test
  fun `looks up the trailer of the shown title and shows it once found`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA), fakeTitle(2))))
    val viewModel = ResultViewModel(filters, repository)
    assertEquals(listOf(TitleId("tt1")), repository.trailerRequests)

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
    val viewModel = ResultViewModel(filters, repository)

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
    val viewModel = ResultViewModel(filters, repository)

    repository.respondPlex(ApiResult.Success(plexA))
    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerA))
    assertEquals(ResultPage.Showing(fakeTitle(1), plexA, trailerA), viewModel.uiState.value.page)

    viewModel.rollAgain()
    repository.respondTrailer(TitleId("tt2"), ApiResult.Success(trailerA))
    repository.respondPlex(ApiResult.Success(plexA))
    assertEquals(ResultPage.Showing(fakeTitle(2), plexA, trailerA), viewModel.uiState.value.page)
  }

  @Test
  fun `a trailer found after roll again lands on its own title only`() {
    repository.respond(
        ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA), fakeTitle(2, plexUrl = plexA))),
    )
    val viewModel = ResultViewModel(filters, repository)

    viewModel.rollAgain()
    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerA))

    assertEquals(
        ResultPage.Showing(fakeTitle(2, plexUrl = plexA), plexA, trailerUrl = null),
        viewModel.uiState.value.page,
    )
    assertEquals(listOf(TitleId("tt1"), TitleId("tt2")), repository.trailerRequests)
    viewModel.showPrevious()
    assertEquals(
        ResultPage.Showing(fakeTitle(1, plexUrl = plexA), plexA, trailerA),
        viewModel.uiState.value.page,
    )
  }

  @Test
  fun `a second roll while the next recording is in flight is ignored`() {
    repository.respond(
        ApiResult.Success(List(3) { fakeTitle(it, plexUrl = "https://watch.plex.tv/movie/$it") }),
    )
    val viewModel = ResultViewModel(filters, repository)
    assertEquals(TitleId("tt0"), shownTitle(viewModel))

    repository.holdSeen()
    viewModel.rollAgain()
    viewModel.rollAgain()
    repository.releaseSeen()

    assertEquals(TitleId("tt1"), shownTitle(viewModel))
    assertEquals(listOf(TitleId("tt0"), TitleId("tt1")), repository.seenRequests)
    assertEquals(listOf(filters), repository.batchRequests)

    viewModel.rollAgain()

    assertEquals(TitleId("tt2"), shownTitle(viewModel))
    assertEquals(listOf(filters), repository.batchRequests)
  }

  @Test
  fun `steps back and forward through every roll, stopping at both ends`() {
    repository.respond(ApiResult.Success(List(3) { fakeTitle(it, plexUrl = plexA) }))
    val viewModel = ResultViewModel(filters, repository)
    viewModel.rollAgain()
    viewModel.rollAgain()

    val back = List(3) { viewModel.showPrevious().let { shownTitle(viewModel) } }
    val forward = List(3) { viewModel.showNext().let { shownTitle(viewModel) } }

    assertEquals(listOf("tt1", "tt0", "tt0").map(::TitleId), back)
    assertEquals(listOf("tt1", "tt2", "tt2").map(::TitleId), forward)
    assertEquals(listOf(filters), repository.batchRequests)
    assertEquals(listOf("tt0", "tt1", "tt2").map(::TitleId), repository.seenRequests)
  }

  @Test
  fun `says whether there are rolls before and after the shown one`() {
    repository.respond(ApiResult.Success(List(2) { fakeTitle(it, plexUrl = plexA) }))
    val viewModel = ResultViewModel(filters, repository)
    val ends = { viewModel.uiState.value.let { it.hasPrevious to it.hasNext } }
    assertEquals(false to false, ends())

    viewModel.rollAgain()
    assertEquals(true to false, ends())

    viewModel.showPrevious()
    assertEquals(false to true, ends())
  }

  @Test
  fun `roll again after stepping back adds the new title at the end and shows it`() {
    repository.respond(ApiResult.Success(List(3) { fakeTitle(it, plexUrl = plexA) }))
    val viewModel = ResultViewModel(filters, repository)
    viewModel.rollAgain()
    viewModel.showPrevious()

    viewModel.rollAgain()

    assertEquals(TitleId("tt2"), shownTitle(viewModel))
    viewModel.showPrevious()
    assertEquals(TitleId("tt1"), shownTitle(viewModel))
    viewModel.showPrevious()
    assertEquals(TitleId("tt0"), shownTitle(viewModel))
  }

  @Test
  fun `a failed roll can be left, and roll again replaces it`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(0, plexUrl = plexA))))
    repository.respond(ApiResult.Failure(ApiError.Unreachable))
    val viewModel = ResultViewModel(filters, repository)
    viewModel.rollAgain()
    assertEquals(ResultPage.Failed(ApiError.Unreachable), viewModel.uiState.value.page)

    viewModel.showPrevious()
    assertEquals(TitleId("tt0"), shownTitle(viewModel))

    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA))))
    viewModel.rollAgain()
    assertEquals(TitleId("tt1"), shownTitle(viewModel))
    viewModel.showPrevious()
    assertEquals(TitleId("tt0"), shownTitle(viewModel))
    assertEquals(false, viewModel.uiState.value.hasPrevious)
  }

  @Test
  fun `a roll that lands while stepped back leaves the earlier title on screen`() {
    repository.respond(ApiResult.Success(List(2) { fakeTitle(it, plexUrl = plexA) }))
    val viewModel = ResultViewModel(filters, repository)
    repository.holdSeen()
    viewModel.rollAgain()
    viewModel.showPrevious()

    repository.releaseSeen()

    assertEquals(TitleId("tt0"), shownTitle(viewModel))
    viewModel.showNext()
    assertEquals(TitleId("tt1"), shownTitle(viewModel))
  }

  @Test
  fun `roll again while stepped back during a roll shows that roll without starting another`() {
    repository.respond(ApiResult.Success(List(3) { fakeTitle(it, plexUrl = plexA) }))
    val viewModel = ResultViewModel(filters, repository)
    repository.holdSeen()
    viewModel.rollAgain()
    viewModel.showPrevious()

    viewModel.rollAgain()
    assertEquals(ResultPage.Loading, viewModel.uiState.value.page)
    repository.releaseSeen()

    assertEquals(TitleId("tt1"), shownTitle(viewModel))
    assertEquals(listOf("tt0", "tt1").map(::TitleId), repository.seenRequests)
  }

  private fun shownTitle(viewModel: ResultViewModel): TitleId {
    val state = viewModel.uiState.value.page
    check(state is ResultPage.Showing) { "Expected a shown title, got $state" }
    return state.title.id
  }
}
