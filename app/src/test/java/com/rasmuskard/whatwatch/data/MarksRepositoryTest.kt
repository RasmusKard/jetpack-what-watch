package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MarksRepositoryTest {
  private val titles = FakeTitleRepository()
  private val store = InMemoryWatchlistStore()

  @Test
  fun `shows a Don't suggest again mark at once and sends it to the server`() = runTest {
    val repository = repository()

    repository.toggle(Mark.NotSuggested, id(1))

    assertEquals(listOf(id(1)), repository.marks.value.notSuggested)
    assertEquals(listOf(id(1) to true), titles.writeRequests)
    titles.respondWrite(ApiResult.Success(Unit))
    runCurrent()
    assertEquals(listOf(id(1)), repository.marks.value.notSuggested)
  }

  @Test
  fun `takes the mark back when the server refuses it`() = runTest {
    val repository = repository()
    repository.toggle(Mark.NotSuggested, id(1))

    titles.respondWrite(ApiResult.Failure(ApiError.Unreachable))
    runCurrent()

    assertEquals(emptyList<TitleId>(), repository.marks.value.notSuggested)
  }

  @Test
  fun `sends 2 quick presses in press order, so the last one wins`() = runTest {
    val repository = repository()

    repository.toggle(Mark.NotSuggested, id(1))
    repository.toggle(Mark.NotSuggested, id(1))
    assertEquals(listOf(id(1) to true), titles.writeRequests)
    titles.respondWrite(ApiResult.Success(Unit))
    runCurrent()

    assertEquals(listOf(id(1) to true, id(1) to false), titles.writeRequests)
    titles.respondWrite(ApiResult.Success(Unit))
    runCurrent()
    assertEquals(emptyList<TitleId>(), repository.marks.value.notSuggested)
  }

  @Test
  fun `keeps the watchlist on the device only, for the next start`() = runTest {
    val repository = repository()

    repository.toggle(Mark.Watchlist, id(1))
    repository.toggle(Mark.Watchlist, id(2))
    repository.toggle(Mark.Watchlist, id(3))
    repository.toggle(Mark.Watchlist, id(1))

    assertEquals(listOf(id(3), id(2)), repository.marks.value.watchlist)
    assertEquals(listOf(id(3), id(2)), repository().marks.value.watchlist)
    assertEquals(emptyList<Pair<TitleId, Boolean>>(), titles.writeRequests)
  }

  @Test
  fun `loads the server's list, keeping the marks changed while it loads`() = runTest {
    val repository = repository()
    titles.respondNotSuggested(ApiResult.Success(listOf(id(2), id(3))))
    repository.refreshNotSuggested()

    val refresh = async { repository.refreshNotSuggested() }
    runCurrent()
    repository.toggle(Mark.NotSuggested, id(1))
    repository.toggle(Mark.NotSuggested, id(3))
    titles.respondNotSuggested(ApiResult.Success(listOf(id(4), id(3), id(2))))

    assertEquals(ApiResult.Success(Unit), refresh.await())
    runCurrent()
    assertEquals(listOf(id(1), id(4), id(2)), repository.marks.value.notSuggested)
    assertEquals(listOf(id(1) to true), titles.writeRequests)
    titles.respondWrite(ApiResult.Success(Unit))
    runCurrent()
    assertEquals(listOf(id(1) to true, id(3) to false), titles.writeRequests)
  }

  @Test
  fun `keeps the marks when the server's list cannot be loaded`() = runTest {
    val repository = repository()
    repository.toggle(Mark.NotSuggested, id(1))
    titles.respondWrite(ApiResult.Success(Unit))
    titles.respondNotSuggested(ApiResult.Failure(ApiError.RateLimited))

    assertEquals(ApiResult.Failure(ApiError.RateLimited), repository.refreshNotSuggested())
    assertEquals(listOf(id(1)), repository.marks.value.notSuggested)
  }

  private fun TestScope.repository() = MarksRepository(titles, store, backgroundScope)
}

private fun id(index: Int) = TitleId("tt$index")
