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
    assertEquals(ResultUiState.Loading, viewModel.uiState.value)

    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA), fakeTitle(2))))

    assertEquals(
        ResultUiState.Showing(fakeTitle(1, plexUrl = plexA), plexA, trailerUrl = null),
        viewModel.uiState.value,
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

    assertEquals(ResultUiState.Failed(ApiError.RateLimited), viewModel.uiState.value)
    assertEquals(listOf(TitleId("tt1")), repository.seenRequests)
    assertEquals(emptyList<TitleId>(), repository.plexRequests)
    assertEquals(emptyList<TitleId>(), repository.trailerRequests)
  }

  @Test
  fun `an empty batch is NoMatch`() {
    repository.respond(ApiResult.Success(emptyList()))

    assertEquals(ResultUiState.NoMatch, ResultViewModel(filters, repository).uiState.value)
  }

  @Test
  fun `a failed batch is Failed, and roll again retries`() {
    repository.respond(ApiResult.Failure(ApiError.Unreachable))
    val viewModel = ResultViewModel(filters, repository)
    assertEquals(ResultUiState.Failed(ApiError.Unreachable), viewModel.uiState.value)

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
        ResultUiState.Showing(fakeTitle(1), plexUrl = null, trailerUrl = null),
        viewModel.uiState.value,
    )
    assertEquals(listOf(TitleId("tt1")), repository.plexRequests)

    repository.respondPlex(ApiResult.Success(plexA))

    assertEquals(
        ResultUiState.Showing(fakeTitle(1), plexA, trailerUrl = null),
        viewModel.uiState.value,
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
          ResultUiState.Showing(fakeTitle(index), plexUrl = null, trailerUrl = null),
          viewModel.uiState.value,
      )
    }
  }

  @Test
  fun `roll again during a lookup drops it and shows the next title`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1), fakeTitle(2, plexUrl = plexA))))
    val viewModel = ResultViewModel(filters, repository)

    viewModel.rollAgain()
    repository.respondPlex(ApiResult.Success("https://watch.plex.tv/movie/late"))

    assertEquals(
        ResultUiState.Showing(fakeTitle(2, plexUrl = plexA), plexA, trailerUrl = null),
        viewModel.uiState.value,
    )
  }

  @Test
  fun `looks up the trailer of the shown title and shows it once found`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA), fakeTitle(2))))
    val viewModel = ResultViewModel(filters, repository)
    assertEquals(listOf(TitleId("tt1")), repository.trailerRequests)

    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerA))

    assertEquals(
        ResultUiState.Showing(fakeTitle(1, plexUrl = plexA), plexA, trailerA),
        viewModel.uiState.value,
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
          ResultUiState.Showing(fakeTitle(index, plexUrl = plexA), plexA, trailerUrl = null),
          viewModel.uiState.value,
      )
    }
  }

  @Test
  fun `keeps both links when the Plex and trailer lookups land in either order`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1), fakeTitle(2))))
    val viewModel = ResultViewModel(filters, repository)

    repository.respondPlex(ApiResult.Success(plexA))
    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerA))
    assertEquals(ResultUiState.Showing(fakeTitle(1), plexA, trailerA), viewModel.uiState.value)

    viewModel.rollAgain()
    repository.respondTrailer(TitleId("tt2"), ApiResult.Success(trailerA))
    repository.respondPlex(ApiResult.Success(plexA))
    assertEquals(ResultUiState.Showing(fakeTitle(2), plexA, trailerA), viewModel.uiState.value)
  }

  @Test
  fun `a trailer found after roll again never shows on the next title`() {
    repository.respond(
        ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexA), fakeTitle(2, plexUrl = plexA))),
    )
    val viewModel = ResultViewModel(filters, repository)

    viewModel.rollAgain()
    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerA))

    assertEquals(
        ResultUiState.Showing(fakeTitle(2, plexUrl = plexA), plexA, trailerUrl = null),
        viewModel.uiState.value,
    )
    assertEquals(listOf(TitleId("tt1"), TitleId("tt2")), repository.trailerRequests)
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

  private fun shownTitle(viewModel: ResultViewModel): TitleId {
    val state = viewModel.uiState.value
    check(state is ResultUiState.Showing) { "Expected a shown title, got $state" }
    return state.title.id
  }
}
