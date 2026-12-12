package com.rasmuskard.whatwatch.ui.filters

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.MainDispatcherRule
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.DataModule
import com.rasmuskard.whatwatch.data.FakeReleaseRepository
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.FilterPreset
import com.rasmuskard.whatwatch.data.FilterPresetStore
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.InMemoryLastFiltersStore
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.data.clearedPreferences
import com.rasmuskard.whatwatch.data.fakeRelease
import com.rasmuskard.whatwatch.update.AvailableUpdate
import com.rasmuskard.whatwatch.update.testAppUpdater
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class)
class FiltersViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  @get:Rule val mainDispatcherRule = MainDispatcherRule(dispatcher)

  private val store = FilterPresetStore(clearedPreferences("filter_presets_vm"), DataModule.json())
  private val repository = FakeTitleRepository()
  private val lastFilters = InMemoryLastFiltersStore()
  private lateinit var viewModel: FiltersViewModel

  @Before
  fun createViewModel() {
    viewModel = FiltersViewModel(store, repository, lastFilters, testAppUpdater())
  }

  @Test
  fun `starts at movies, rating 7_0 and up, 1965 and later, 10 000 votes and up, no presets`() {
    assertEquals(
        FiltersUiState(
            filters =
                Filters(
                    kinds = TitleKinds.Movies,
                    ratingTenths = Bounds(min = 70, max = null),
                    years = Bounds(min = 1965, max = null),
                    minVotes = 10_000,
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
    viewModel.update(Filters.Default.copy(minVotes = 20_000))
    viewModel.savePreset()
    viewModel.update(Filters.Default.copy(minVotes = 50_000))
    viewModel.savePreset()

    val presets = viewModel.uiState.value.presets
    assertEquals(listOf(1, 2), presets.map { it.id })
    assertEquals(listOf(20_000, 50_000), presets.map { it.filters.minVotes })
    assertEquals(presets, store.presets())
  }

  @Test
  fun `loads a preset's filters and keeps every preset`() {
    val shows = Filters.Default.copy(kinds = TitleKinds.Shows)
    viewModel.update(shows)
    viewModel.savePreset()
    val preset = viewModel.uiState.value.presets.single()
    viewModel.update(Filters.Default.copy(minVotes = 50_000))

    viewModel.loadPreset(preset)

    assertEquals(shows, viewModel.uiState.value.filters)
    assertEquals(listOf(preset), viewModel.uiState.value.presets)
  }

  @Test
  fun `saves nothing at the default filters`() {
    assertFalse(viewModel.uiState.value.canSavePreset)

    viewModel.savePreset()

    assertEquals(emptyList<FilterPreset>(), viewModel.uiState.value.presets)
    assertEquals(emptyList<FilterPreset>(), store.presets())
  }

  @Test
  fun `saves changed filters once, and again only after they change`() {
    val shows = Filters.Default.copy(kinds = TitleKinds.Shows)
    viewModel.update(shows)
    assertTrue(viewModel.uiState.value.canSavePreset)

    viewModel.savePreset()
    assertFalse(viewModel.uiState.value.canSavePreset)
    viewModel.savePreset()
    viewModel.update(shows.copy(minVotes = 50_000))
    assertTrue(viewModel.uiState.value.canSavePreset)

    assertEquals(listOf(shows), store.presets().map { it.filters })
  }

  @Test
  fun `deletes a preset from the screen and the store, keeps the filters, and allows saving them again`() {
    val shows = Filters.Default.copy(kinds = TitleKinds.Shows)
    val both = Filters.Default.copy(kinds = TitleKinds.Both)
    viewModel.update(both)
    viewModel.savePreset()
    viewModel.update(shows)
    viewModel.savePreset()

    viewModel.deletePreset(viewModel.uiState.value.presets.last())

    assertEquals(listOf(both), viewModel.uiState.value.presets.map { it.filters })
    assertEquals(viewModel.uiState.value.presets, store.presets())
    assertEquals(shows, viewModel.uiState.value.filters)
    assertTrue(viewModel.uiState.value.canSavePreset)
  }

  @Test
  fun `the count follows the filters and is unknown while a change is pending`() {
    val shows = Filters.Default.copy(kinds = TitleKinds.Shows)
    repository.respondCount(ApiResult.Success(120))
    repository.respondCount(ApiResult.Success(7))
    dispatcher.scheduler.advanceUntilIdle()
    assertEquals(120, viewModel.uiState.value.matchCount)

    viewModel.update(shows)

    assertNull(viewModel.uiState.value.matchCount)
    dispatcher.scheduler.advanceUntilIdle()
    assertEquals(7, viewModel.uiState.value.matchCount)
    assertEquals(listOf(Filters.Default, shows), repository.countRequests)
  }

  @Test
  fun `quick filter changes send one request, for the last filters`() {
    repository.respondCount(ApiResult.Success(42))

    val steps = changeFiltersQuickly()
    assertEquals(emptyList<Filters>(), repository.countRequests)
    dispatcher.scheduler.advanceUntilIdle()

    assertEquals(listOf(steps.last()), repository.countRequests)
    assertEquals(42, viewModel.uiState.value.matchCount)
  }

  @Test
  fun `an answer for filters that have since changed is dropped`() {
    val first = Filters.Default.copy(minVotes = 1_000)
    val second = Filters.Default.copy(minVotes = 2_000)
    viewModel.update(first)
    dispatcher.scheduler.advanceUntilIdle()
    viewModel.update(second)
    repository.respondCount(ApiResult.Success(5))
    repository.respondCount(ApiResult.Success(9))
    dispatcher.scheduler.advanceUntilIdle()

    assertEquals(listOf(first, second), repository.countRequests)
    assertEquals(9, viewModel.uiState.value.matchCount)
  }

  @Test
  fun `a failed count leaves the count unknown and the filters usable`() {
    repository.respondCount(ApiResult.Failure(ApiError.Unreachable))
    dispatcher.scheduler.advanceUntilIdle()

    assertNull(viewModel.uiState.value.matchCount)

    val shows = Filters.Default.copy(kinds = TitleKinds.Shows)
    viewModel.update(shows)
    repository.respondCount(ApiResult.Success(3))
    dispatcher.scheduler.advanceUntilIdle()

    assertEquals(shows, viewModel.uiState.value.filters)
    assertEquals(3, viewModel.uiState.value.matchCount)
  }

  @Test
  fun `after a restart the filters are as the viewer left them`() {
    val left = Filters.Default.copy(kinds = TitleKinds.Shows, minVotes = 50_000)
    viewModel.update(left)
    dispatcher.scheduler.advanceUntilIdle()

    val restarted = FiltersViewModel(store, repository, lastFilters, testAppUpdater())

    assertEquals(left, restarted.uiState.value.filters)
  }

  @Test
  fun `after a restart a loaded preset is the filters`() {
    viewModel.update(Filters.Default.copy(kinds = TitleKinds.Shows))
    viewModel.savePreset()
    viewModel.update(Filters.Default)

    viewModel.loadPreset(viewModel.uiState.value.presets.single())
    dispatcher.scheduler.advanceUntilIdle()

    assertEquals(
        Filters.Default.copy(kinds = TitleKinds.Shows),
        FiltersViewModel(store, repository, lastFilters, testAppUpdater()).uiState.value.filters,
    )
  }

  @Test
  fun `after a restart reset filters is the defaults`() {
    viewModel.update(Filters.Default.copy(minVotes = 50_000))
    dispatcher.scheduler.advanceUntilIdle()
    viewModel.update(Filters.Default)
    dispatcher.scheduler.advanceUntilIdle()

    assertEquals(
        Filters.Default,
        FiltersViewModel(store, repository, lastFilters, testAppUpdater()).uiState.value.filters,
    )
  }

  @Test
  fun `quick filter changes are saved once, as the last filters, after the changes pause`() {
    val steps = changeFiltersQuickly()
    assertEquals(emptyList<Filters>(), lastFilters.saved)
    dispatcher.scheduler.advanceUntilIdle()

    assertEquals(listOf(steps.last()), lastFilters.saved)
  }

  @Test
  fun `a change still waiting for the pause is saved when the screen is closed`() {
    val owner = ViewModelStore()
    val factory = viewModelFactory {
      initializer { FiltersViewModel(store, repository, lastFilters, testAppUpdater()) }
    }
    val closing = ViewModelProvider(owner, factory)[FiltersViewModel::class.java]
    val shows = Filters.Default.copy(kinds = TitleKinds.Shows)

    closing.update(shows)
    dispatcher.scheduler.runCurrent()
    owner.clear()

    assertEquals(listOf(shows), lastFilters.saved)
  }

  @Test
  fun `changing away from the restored filters and back again saves the restored filters`() {
    val shows = Filters.Default.copy(kinds = TitleKinds.Shows)

    viewModel.update(shows)
    dispatcher.scheduler.advanceUntilIdle()
    viewModel.update(Filters.Default)
    dispatcher.scheduler.advanceUntilIdle()

    assertEquals(listOf(shows, Filters.Default), lastFilters.saved)
  }

  @Test
  fun `saves nothing at startup`() {
    val restored = InMemoryLastFiltersStore(Filters.Default.copy(kinds = TitleKinds.Shows))

    FiltersViewModel(store, repository, restored, testAppUpdater())
    dispatcher.scheduler.advanceUntilIdle()

    assertEquals(emptyList<Filters>(), restored.saved + lastFilters.saved)
  }

  @Test
  fun `exposes the update the updater found`() {
    val release = fakeRelease("0.2.0")
    val withUpdate =
        FiltersViewModel(
            store,
            repository,
            lastFilters,
            testAppUpdater(FakeReleaseRepository(ApiResult.Success(release))),
        )

    dispatcher.scheduler.advanceUntilIdle()

    assertEquals(AvailableUpdate(release), withUpdate.uiState.value.update)
  }

  private fun changeFiltersQuickly(): List<Filters> {
    val steps = (1..4).map { Filters.Default.copy(minVotes = it * 1_000) }
    steps.forEach {
      viewModel.update(it)
      dispatcher.scheduler.advanceTimeBy(100)
      dispatcher.scheduler.runCurrent()
    }
    return steps
  }
}
