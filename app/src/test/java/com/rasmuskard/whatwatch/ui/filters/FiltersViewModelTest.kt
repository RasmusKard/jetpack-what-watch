package com.rasmuskard.whatwatch.ui.filters

import com.rasmuskard.whatwatch.MainDispatcherRule
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.InMemoryFilterPresetStore
import com.rasmuskard.whatwatch.data.InMemoryLastFiltersStore
import com.rasmuskard.whatwatch.data.MatchCount
import com.rasmuskard.whatwatch.data.TitleKinds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FiltersViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  @get:Rule val mainDispatcherRule = MainDispatcherRule(dispatcher)

  private val store = InMemoryFilterPresetStore()
  private val repository = FakeTitleRepository()
  private val lastFilters = InMemoryLastFiltersStore()
  private lateinit var viewModel: FiltersViewModel

  @Before
  fun createViewModel() {
    viewModel = FiltersViewModel(store, repository, lastFilters)
  }

  @Test
  fun `starts at both kinds, rating 5_0 and up, 1965 and later, 5 000 votes and up, no presets`() {
    assertEquals(
        FiltersUiState(
            filters =
                Filters(
                    kinds = TitleKinds.Both,
                    ratingTenths = Bounds(min = 50, max = null),
                    years = Bounds(min = 1965, max = null),
                    minVotes = 5_000,
                    genres = emptyMap(),
                ),
            presets = emptyList(),
            matchCount = null,
        ),
        viewModel.uiState.value,
    )
  }

  @Test
  fun `saves the current filters as presets numbered in order and writes them to the store`() {
    viewModel.update(Filters.Default.copy(minVotes = 10_000))
    viewModel.savePreset()
    viewModel.update(Filters.Default.copy(minVotes = 50_000))
    viewModel.savePreset()

    val presets = viewModel.uiState.value.presets
    assertEquals(listOf(1, 2), presets.map { it.id })
    assertEquals(listOf(10_000, 50_000), presets.map { it.filters.minVotes })
    assertEquals(presets, store.presets())
  }

  @Test
  fun `loads a preset's filters and keeps every preset`() {
    viewModel.savePreset()
    val preset = viewModel.uiState.value.presets.single()
    viewModel.update(Filters.Default.copy(kinds = TitleKinds.Shows))

    viewModel.loadPreset(preset)

    assertEquals(Filters.Default, viewModel.uiState.value.filters)
    assertEquals(listOf(preset), viewModel.uiState.value.presets)
  }

  @Test
  fun `the count follows the filters and is unknown while a change is pending`() {
    val shows = Filters.Default.copy(kinds = TitleKinds.Shows)
    repository.respondCount(ApiResult.Success(MatchCount.Exact(120)))
    repository.respondCount(ApiResult.Success(MatchCount.Exact(7)))
    dispatcher.scheduler.advanceUntilIdle()
    assertEquals(MatchCount.Exact(120), viewModel.uiState.value.matchCount)

    viewModel.update(shows)

    assertNull(viewModel.uiState.value.matchCount)
    dispatcher.scheduler.advanceUntilIdle()
    assertEquals(MatchCount.Exact(7), viewModel.uiState.value.matchCount)
    assertEquals(listOf(Filters.Default, shows), repository.countRequests)
  }

  @Test
  fun `quick filter changes send one request, for the last filters`() {
    repository.respondCount(ApiResult.Success(MatchCount.Exact(42)))
    val steps = (1..4).map { Filters.Default.copy(minVotes = it * 1_000) }

    steps.forEach {
      viewModel.update(it)
      dispatcher.scheduler.advanceTimeBy(100)
      dispatcher.scheduler.runCurrent()
    }
    assertEquals(emptyList<Filters>(), repository.countRequests)
    dispatcher.scheduler.advanceUntilIdle()

    assertEquals(listOf(steps.last()), repository.countRequests)
    assertEquals(MatchCount.Exact(42), viewModel.uiState.value.matchCount)
  }

  @Test
  fun `an answer for filters that have since changed is dropped`() {
    val first = Filters.Default.copy(minVotes = 1_000)
    val second = Filters.Default.copy(minVotes = 2_000)
    viewModel.update(first)
    dispatcher.scheduler.advanceUntilIdle()
    viewModel.update(second)
    repository.respondCount(ApiResult.Success(MatchCount.Exact(5)))
    repository.respondCount(ApiResult.Success(MatchCount.Exact(9)))
    dispatcher.scheduler.advanceUntilIdle()

    assertEquals(listOf(first, second), repository.countRequests)
    assertEquals(MatchCount.Exact(9), viewModel.uiState.value.matchCount)
  }

  @Test
  fun `a failed count leaves the count unknown and the filters usable`() {
    repository.respondCount(ApiResult.Failure(ApiError.Unreachable))
    dispatcher.scheduler.advanceUntilIdle()

    assertNull(viewModel.uiState.value.matchCount)

    val shows = Filters.Default.copy(kinds = TitleKinds.Shows)
    viewModel.update(shows)
    repository.respondCount(ApiResult.Success(MatchCount.Exact(3)))
    dispatcher.scheduler.advanceUntilIdle()

    assertEquals(shows, viewModel.uiState.value.filters)
    assertEquals(MatchCount.Exact(3), viewModel.uiState.value.matchCount)
  }

  @Test
  fun `after a restart the filters are as the viewer left them`() {
    val left = Filters.Default.copy(kinds = TitleKinds.Shows, minVotes = 50_000)
    viewModel.update(left)

    val restarted = FiltersViewModel(store, repository, lastFilters)

    assertEquals(left, restarted.uiState.value.filters)
  }

  @Test
  fun `after a restart a loaded preset is the filters`() {
    viewModel.update(Filters.Default.copy(kinds = TitleKinds.Shows))
    viewModel.savePreset()
    viewModel.update(Filters.Default)

    viewModel.loadPreset(viewModel.uiState.value.presets.single())

    assertEquals(
        Filters.Default.copy(kinds = TitleKinds.Shows),
        FiltersViewModel(store, repository, lastFilters).uiState.value.filters,
    )
  }

  @Test
  fun `after a restart reset filters is the defaults`() {
    viewModel.update(Filters.Default.copy(minVotes = 50_000))
    viewModel.update(Filters.Default)

    assertEquals(
        Filters.Default,
        FiltersViewModel(store, repository, lastFilters).uiState.value.filters,
    )
  }
}
