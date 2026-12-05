package com.rasmuskard.whatwatch

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.rasmuskard.whatwatch.navigation.Route
import com.rasmuskard.whatwatch.ui.filters.FiltersRoute
import com.rasmuskard.whatwatch.ui.result.ResultRoute
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.trailer.TrailerRoute

@Composable
fun App(modifier: Modifier = Modifier) {
  AppTheme {
    val backStack = rememberNavBackStack(Route.Filters)
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider =
            entryProvider {
              entry<Route.Filters> {
                FiltersRoute(onRoll = { backStack.add(Route.Result(it)) })
              }
              entry<Route.Result> {
                ResultRoute(
                    it.filters,
                    onWatchTrailer = { backStack.add(Route.Trailer(it)) },
                    onChangeFilters = { backStack.removeLastOrNull() },
                )
              }
              entry<Route.Trailer> {
                TrailerRoute(it.trailer, onDone = { backStack.removeLastOrNull() })
              }
            },
    )
  }
}
