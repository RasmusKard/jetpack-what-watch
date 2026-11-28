package com.rasmuskard.whatwatch.ui.home

import com.rasmuskard.whatwatch.MainDispatcherRule
import com.rasmuskard.whatwatch.data.CatalogItem
import com.rasmuskard.whatwatch.data.FakeCatalogRepository
import com.rasmuskard.whatwatch.data.ItemId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {
  @get:Rule val mainDispatcherRule = MainDispatcherRule()

  private val repository = FakeCatalogRepository()

  @Test
  fun `is loading until the catalog arrives`() = runTest {
    val viewModel = collectedViewModel()

    assertEquals(HomeUiState.Loading, viewModel.uiState.value)
  }

  @Test
  fun `shows the catalog items`() = runTest {
    val viewModel = collectedViewModel()
    val items =
        listOf(
            CatalogItem(ItemId("1"), "One", "https://example.com/1.jpg"),
            CatalogItem(ItemId("2"), "Two", "https://example.com/2.jpg"),
        )

    repository.emit(items)

    assertEquals(HomeUiState.Success(items), viewModel.uiState.value)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  private fun TestScope.collectedViewModel(): HomeViewModel {
    val viewModel = HomeViewModel(repository)
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    return viewModel
  }
}
