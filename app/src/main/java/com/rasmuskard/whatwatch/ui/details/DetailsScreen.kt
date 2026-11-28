package com.rasmuskard.whatwatch.ui.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.CatalogItem
import com.rasmuskard.whatwatch.data.SampleCatalog
import com.rasmuskard.whatwatch.navigation.Route
import com.rasmuskard.whatwatch.ui.StatusMessage
import com.rasmuskard.whatwatch.ui.theme.AppTheme

@Composable
fun DetailsRoute(
    route: Route.Details,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetailsViewModel =
        hiltViewModel<DetailsViewModel, DetailsViewModel.Factory>(
            creationCallback = { factory -> factory.create(route) },
        ),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  DetailsScreen(state = state, onBack = onBack, modifier = modifier)
}

@Composable
fun DetailsScreen(state: DetailsUiState, onBack: () -> Unit, modifier: Modifier = Modifier) {
  Surface(modifier = modifier.fillMaxSize()) {
    when (state) {
      DetailsUiState.Loading -> StatusMessage(stringResource(R.string.loading))
      DetailsUiState.NotFound -> StatusMessage(stringResource(R.string.item_not_found))
      is DetailsUiState.Success -> ItemDetails(state.item, onBack)
    }
  }
}

@Composable
private fun ItemDetails(item: CatalogItem, onBack: () -> Unit) {
  val focusRequester = remember { FocusRequester() }
  Column(
      verticalArrangement = Arrangement.spacedBy(24.dp),
      modifier = Modifier.padding(48.dp),
  ) {
    Text(text = item.title, style = MaterialTheme.typography.displaySmall)
    Button(onClick = onBack, modifier = Modifier.focusRequester(focusRequester)) {
      Text(stringResource(R.string.back))
    }
  }
  LaunchedEffect(Unit) { focusRequester.requestFocus() }
}

@Preview(device = Devices.TV_1080p)
@Composable
internal fun DetailsScreenPreview() {
  AppTheme {
    DetailsScreen(
        state = DetailsUiState.Success(SampleCatalog.first()),
        onBack = {},
    )
  }
}
