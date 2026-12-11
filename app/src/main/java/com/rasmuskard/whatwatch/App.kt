package com.rasmuskard.whatwatch

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.rasmuskard.whatwatch.navigation.Route
import com.rasmuskard.whatwatch.ui.filters.FiltersRoute
import com.rasmuskard.whatwatch.ui.result.ResultRoute
import com.rasmuskard.whatwatch.ui.savedtitle.SavedTitleRoute
import com.rasmuskard.whatwatch.ui.settings.SavedLists
import com.rasmuskard.whatwatch.ui.settings.SettingsScreen
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.trailer.LocalWarmPlayer
import com.rasmuskard.whatwatch.ui.trailer.ParkedPlayer
import com.rasmuskard.whatwatch.ui.trailer.TrailerRoute
import com.rasmuskard.whatwatch.ui.trailer.rememberWarmPlayer

@Composable
fun App(modifier: Modifier = Modifier) {
  AppTheme {
    val warmPlayer = rememberWarmPlayer()
    val backStack = rememberNavBackStack(Route.Filters)
    Box(modifier) {
      ParkedPlayer(warmPlayer)
      CompositionLocalProvider(LocalWarmPlayer provides warmPlayer) {
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryDecorators =
                listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
            entryProvider =
                entryProvider {
                  entry<Route.Filters> {
                    FiltersRoute(
                        onRoll = { backStack.add(Route.Result(it)) },
                        onOpenSettings = { backStack.add(Route.Settings) },
                    )
                  }
                  entry<Route.Result> {
                    ResultRoute(
                        it.filters,
                        onWatchTrailer = { backStack.add(Route.Trailer(it)) },
                        onChangeFilters = { backStack.removeLastOrNull() },
                    )
                  }
                  entry<Route.Settings> {
                    SettingsScreen(SavedLists(), onOpenTitle = { backStack.add(it) })
                  }
                  entry<Route.SavedTitle> {
                    SavedTitleRoute(
                        it.title,
                        onWatchTrailer = { backStack.add(Route.Trailer(it)) },
                    )
                  }
                  entry<Route.Trailer> {
                    TrailerRoute(it.trailer, warmPlayer, onDone = { backStack.removeLastOrNull() })
                  }
                },
        )
      }
    }
  }
}
