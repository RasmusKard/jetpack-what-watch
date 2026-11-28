package com.rasmuskard.whatwatch.ui.details

import com.rasmuskard.whatwatch.MainDispatcherRule
import com.rasmuskard.whatwatch.data.CatalogItem
import com.rasmuskard.whatwatch.data.FakeCatalogRepository
import com.rasmuskard.whatwatch.data.ItemId
import com.rasmuskard.whatwatch.navigation.Route
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DetailsViewModelTest {
  @get:Rule val mainDispatcherRule = MainDispatcherRule()

  private val repository = FakeCatalogRepository()
  private val item = CatalogItem(ItemId("1"), "One", "https://example.com/1.jpg")

  @Test
  fun `is loading until the catalog arrives`() = runTest {
    val viewModel = collectedViewModel(item.id)

    assertEquals(DetailsUiState.Loading, viewModel.uiState.value)
  }

  @Test
  fun `shows the item from the route`() = runTest {
    val viewModel = collectedViewModel(item.id)

    repository.emit(listOf(CatalogItem(ItemId("2"), "Two", "https://example.com/2.jpg"), item))

    assertEquals(DetailsUiState.Success(item), viewModel.uiState.value)
  }

  @Test
  fun `reports an id missing from the catalog as not found`() = runTest {
    val viewModel = collectedViewModel(ItemId("missing"))

    repository.emit(listOf(item))

    assertEquals(DetailsUiState.NotFound, viewModel.uiState.value)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  private fun TestScope.collectedViewModel(id: ItemId): DetailsViewModel {
    val viewModel = DetailsViewModel(Route.Details(id), repository)
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    return viewModel
  }
}
