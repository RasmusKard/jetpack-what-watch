package com.rasmuskard.whatwatch

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.rasmuskard.whatwatch.navigation.Route
import com.rasmuskard.whatwatch.ui.details.DetailsRoute
import com.rasmuskard.whatwatch.ui.home.HomeRoute
import com.rasmuskard.whatwatch.ui.theme.AppTheme

@Composable
fun App(modifier: Modifier = Modifier) {
  AppTheme {
    val backStack = rememberNavBackStack(Route.Home)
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
              entry<Route.Home> { HomeRoute(onItemClick = { backStack.add(Route.Details(it)) }) }
              entry<Route.Details> { route ->
                DetailsRoute(route = route, onBack = { backStack.removeLastOrNull() })
              }
            },
    )
  }
}
