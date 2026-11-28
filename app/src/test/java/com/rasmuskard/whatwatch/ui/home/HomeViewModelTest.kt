package com.rasmuskard.whatwatch.ui.home

import com.rasmuskard.whatwatch.MainDispatcherRule
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.fakeTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {
  @get:Rule val mainDispatcherRule = MainDispatcherRule()

  private val repository = FakeTitleRepository()

  @Test
  fun `shows loading, then the fetched titles`() = runTest {
    val viewModel = subscribedViewModel()
    assertEquals(HomeUiState.Loading, viewModel.uiState.value)

    val titles = List(3) { fakeTitle(it) }
    repository.respond(ApiResult.Success(titles))

    assertEquals(HomeUiState.Titles(titles), viewModel.uiState.value)
  }

  @Test
  fun `shows the error case when the fetch fails`() = runTest {
    val viewModel = subscribedViewModel()

    repository.respond(ApiResult.Failure(ApiError.RateLimited))

    assertEquals(HomeUiState.Error(ApiError.RateLimited), viewModel.uiState.value)
  }

  private fun TestScope.subscribedViewModel(): HomeViewModel {
    val viewModel = HomeViewModel(repository)
    backgroundScope.launch(Dispatchers.Main) {
      viewModel.uiState.collect {}
    }
    return viewModel
  }
}
