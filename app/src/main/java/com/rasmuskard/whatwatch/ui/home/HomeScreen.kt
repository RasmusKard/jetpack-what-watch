package com.rasmuskard.whatwatch.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.CompactCard
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.CatalogItem
import com.rasmuskard.whatwatch.data.ItemId
import com.rasmuskard.whatwatch.data.SampleCatalog
import com.rasmuskard.whatwatch.ui.StatusMessage
import com.rasmuskard.whatwatch.ui.theme.AppTheme

@Composable
fun HomeRoute(
    onItemClick: (ItemId) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  HomeScreen(state = state, onItemClick = onItemClick, modifier = modifier)
}

/**
 * Focus starts on the first card, or on the card that was focused when this screen's saved state
 * was taken.
 */
@Composable
fun HomeScreen(state: HomeUiState, onItemClick: (ItemId) -> Unit, modifier: Modifier = Modifier) {
  Surface(modifier = modifier.fillMaxSize()) {
    when (state) {
      HomeUiState.Loading -> StatusMessage(stringResource(R.string.loading))
      is HomeUiState.Success -> CatalogRow(state.items, onItemClick)
    }
  }
}

@Composable
private fun CatalogRow(items: List<CatalogItem>, onItemClick: (ItemId) -> Unit) {
  var focusedId by rememberSaveable { mutableStateOf<String?>(null) }
  val focusTarget = items.find { it.id.value == focusedId } ?: items.firstOrNull()
  val focusRequester = remember { FocusRequester() }
  LazyRow(
      contentPadding = PaddingValues(48.dp),
      horizontalArrangement = Arrangement.spacedBy(24.dp),
  ) {
    items(items, key = { it.id.value }) { item ->
      val restoresFocus = item == focusTarget
      CompactCard(
          onClick = { onItemClick(item.id) },
          image = {
            AsyncImage(
                model = item.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
          },
          title = {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp),
            )
          },
          modifier =
              Modifier.size(width = 240.dp, height = 135.dp)
                  .then(if (restoresFocus) Modifier.focusRequester(focusRequester) else Modifier)
                  .onFocusChanged { if (it.isFocused) focusedId = item.id.value },
      )
      if (restoresFocus) LaunchedEffect(Unit) { focusRequester.requestFocus() }
    }
  }
}

@Preview(device = Devices.TV_1080p)
@Composable
internal fun HomeScreenPreview() {
  AppTheme {
    HomeScreen(
        state = HomeUiState.Success(SampleCatalog),
        onItemClick = {},
    )
  }
}
