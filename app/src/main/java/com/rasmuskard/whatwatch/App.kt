package com.rasmuskard.whatwatch

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.rasmuskard.whatwatch.navigation.Route
import com.rasmuskard.whatwatch.ui.filters.FiltersRoute
import com.rasmuskard.whatwatch.ui.result.ResultRoute
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.trailer.LocalWarmPlayer
import com.rasmuskard.whatwatch.ui.trailer.TrailerRoute
import com.rasmuskard.whatwatch.ui.trailer.WarmPlayer

@Composable
fun App(modifier: Modifier = Modifier) {
  AppTheme {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val warmPlayer = remember { WarmPlayer(context, lifecycle) }
    val backStack = rememberNavBackStack(Route.Filters)
    androidx.compose.foundation.layout.Box(modifier) {
      if (warmPlayer.parked) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { warmPlayer.view() },
            modifier = Modifier.fillMaxSize(),
        )
      }
      androidx.compose.runtime.CompositionLocalProvider(LocalWarmPlayer provides warmPlayer) {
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
                    TrailerRoute(it.trailer, warmPlayer, onDone = { backStack.removeLastOrNull() })
                  }
                },
        )
      }
    }
  }
}
