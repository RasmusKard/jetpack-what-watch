package com.rasmuskard.whatwatch.ui.settings

import com.rasmuskard.whatwatch.MainDispatcherRule
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.InMemoryWatchlistStore
import com.rasmuskard.whatwatch.data.Mark
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.fakeTitle
import com.rasmuskard.whatwatch.data.testMarks
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {
  @get:Rule val mainDispatcherRule = MainDispatcherRule()

  private val titles = FakeTitleRepository()
  private val marks = testMarks(titles, InMemoryWatchlistStore(listOf(id(2), id(1))))

  @Test
  fun `lists both lists from 1 fetch, newest first, without titles the server no longer has`() =
      runTest {
        titles.respondNotSuggested(ApiResult.Success(listOf(id(3), id(1))))
        titles.respondTitlesById(ApiResult.Success(listOf(fakeTitle(3), fakeTitle(1))))

        val viewModel = subscribed(SettingsViewModel(marks, titles))

        assertEquals(listOf(listOf(id(2), id(1), id(3))), titles.titlesByIdRequests)
        assertEquals(
            SavedLists.Loaded(
                watchlist = listOf(fakeTitle(1)),
                notSuggested = listOf(fakeTitle(3), fakeTitle(1)),
            ),
            viewModel.lists.value,
        )
      }

  @Test
  fun `a title unmarked after loading leaves its list without another fetch`() = runTest {
    titles.respondNotSuggested(ApiResult.Success(listOf(id(3))))
    titles.respondTitlesById(ApiResult.Success(listOf(fakeTitle(1), fakeTitle(2), fakeTitle(3))))
    val viewModel = subscribed(SettingsViewModel(marks, titles))

    marks.toggle(Mark.Watchlist, id(2))
    marks.toggle(Mark.NotSuggested, id(1))

    assertEquals(
        SavedLists.Loaded(
            watchlist = listOf(fakeTitle(1)),
            notSuggested = listOf(fakeTitle(1), fakeTitle(3)),
        ),
        viewModel.lists.value,
    )
    assertEquals(1, titles.titlesByIdRequests.size)
  }

  @Test
  fun `loads until the server answers, and fails when either request fails`() = runTest {
    val loading = subscribed(SettingsViewModel(marks, titles))
    assertEquals(SavedLists.Loading, loading.lists.value)

    titles.respondNotSuggested(ApiResult.Failure(ApiError.RateLimited))
    assertEquals(SavedLists.Failed(ApiError.RateLimited), loading.lists.value)

    titles.respondNotSuggested(ApiResult.Success(emptyList()))
    titles.respondTitlesById(ApiResult.Failure(ApiError.Unreachable))
    assertEquals(
        SavedLists.Failed(ApiError.Unreachable),
        subscribed(SettingsViewModel(marks, titles)).lists.value,
    )
  }
}

private fun TestScope.subscribed(viewModel: SettingsViewModel) = viewModel.also {
  backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { it.lists.collect {} }
}

private fun id(index: Int) = TitleId("tt$index")
