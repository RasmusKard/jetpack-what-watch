# Compose for TV examples

Each example applies the rules named in its heading. The examples compile against this repo's version catalog. Imports from the app's own packages are left out: `R`, `WhileUiSubscribed` (in `ui`) and `FakeImageLoaderRule` (in the test sources).

## View model with one sealed UI state (S1)

`TitleSource` stands in for a repository.

```kotlin
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class Title(val id: String, val name: String)

class TitleSource @Inject constructor() {
  fun titles(): Flow<List<Title>> = flowOf(listOf(Title("tt0", "Title 0"), Title("tt1", "Title 1")))
}

sealed interface TitlesUiState {
  data object Loading : TitlesUiState

  data class Success(val titles: List<Title>) : TitlesUiState
}

@HiltViewModel
class TitlesViewModel @Inject constructor(source: TitleSource) : ViewModel() {
  val uiState: StateFlow<TitlesUiState> =
      source
          .titles()
          .map(TitlesUiState::Success)
          .stateIn(viewModelScope, WhileUiSubscribed, TitlesUiState.Loading)
}
```

## Route, screen, initial focus and focus restoration (S2, S3, F1, F2, F3)

The focus request sits in `TitleList`, which is composed only once titles exist. The focused title's id survives navigation and process death through `rememberSaveable`. When that id is gone, focus falls back to the first title.

```kotlin
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.Surface
import androidx.tv.material3.Text

@Composable
fun TitlesRoute(
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TitlesViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  TitlesScreen(state = state, onOpen = onOpen, modifier = modifier)
}

@Composable
fun TitlesScreen(state: TitlesUiState, onOpen: (String) -> Unit, modifier: Modifier = Modifier) {
  Surface(modifier = modifier.fillMaxSize()) {
    when (state) {
      TitlesUiState.Loading -> Text(stringResource(R.string.loading))
      is TitlesUiState.Success -> TitleList(state.titles, onOpen)
    }
  }
}

@Composable
private fun TitleList(titles: List<Title>, onOpen: (String) -> Unit) {
  var focusedId by rememberSaveable { mutableStateOf<String?>(null) }
  val focusTarget = titles.find { it.id == focusedId } ?: titles.firstOrNull()
  val focusRequester = remember { FocusRequester() }
  LazyColumn {
    items(titles, key = { it.id }, contentType = { "title" }) { title ->
      val restoresFocus = title == focusTarget
      Button(
          onClick = { onOpen(title.id) },
          modifier =
              Modifier.then(
                      if (restoresFocus) Modifier.focusRequester(focusRequester) else Modifier,
                  )
                  .onFocusChanged { if (it.isFocused) focusedId = title.id },
      ) {
        Text(title.name)
      }
      if (restoresFocus) LaunchedEffect(Unit) { focusRequester.requestFocus() }
    }
  }
}
```

## Rows that remember their focused item (F4)

```kotlin
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.tv.material3.Button
import androidx.tv.material3.Text

data class Shelf(val name: String, val titles: List<Title>)

@Composable
fun Shelves(shelves: List<Shelf>, onOpen: (String) -> Unit, modifier: Modifier = Modifier) {
  LazyColumn(modifier = modifier) {
    items(shelves, key = { it.name }, contentType = { "shelf" }) { shelf ->
      LazyRow(modifier = Modifier.focusRestorer()) {
        items(shelf.titles, key = { it.id }, contentType = { "title" }) { title ->
          Button(onClick = { onOpen(title.id) }) { Text(title.name) }
        }
      }
    }
  }
}
```

## A group that sends entering focus to its primary action (F5)

```kotlin
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.tv.material3.Button
import androidx.tv.material3.Text

@Composable
fun RollActions(
    rollLabel: String,
    filtersLabel: String,
    onRoll: () -> Unit,
    onFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val rollRequester = remember { FocusRequester() }
  Row(
      modifier =
          modifier.focusGroup().focusProperties { onEnter = { rollRequester.requestFocus() } },
  ) {
    Button(onClick = onFilters) { Text(filtersLabel) }
    Button(onClick = onRoll, modifier = Modifier.focusRequester(rollRequester)) {
      Text(rollLabel)
    }
  }
}

@Composable
fun RememberingRow(labels: List<String>, onClick: (String) -> Unit, modifier: Modifier = Modifier) {
  Row(modifier = modifier.focusGroup().focusRestorer()) {
    labels.forEach { label -> Button(onClick = { onClick(label) }) { Text(label) } }
  }
}
```

## A remote key shortcut (F7)

The handler sees only key events that the focused child does not consume, and it consumes only the key it handles.

```kotlin
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type

@Composable
fun RollOnPlayKey(
    onRoll: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
  Box(
      modifier =
          modifier.onKeyEvent { event ->
            if (event.type == KeyEventType.KeyUp && event.key == Key.MediaPlayPause) {
              onRoll()
              true
            } else {
              false
            }
          },
  ) {
    content()
  }
}
```

## Focus look through component parameters (F8)

The values here are placeholders. `tv-design-rules` and the theme decide the real ones.

```kotlin
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text

@Composable
fun FocusStyledButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
  Button(
      onClick = onClick,
      modifier = modifier,
      scale = ButtonDefaults.scale(focusedScale = 1.05f),
      colors =
          ButtonDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.primary,
              focusedContentColor = MaterialTheme.colorScheme.onPrimary,
          ),
      border =
          ButtonDefaults.border(
              focusedBorder = Border(BorderStroke(2.dp, MaterialTheme.colorScheme.border)),
          ),
  ) {
    Text(text)
  }
}
```

## Screen test in keyboard input mode (T1, T2, T3, T5)

```kotlin
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TitlesScreenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @get:Rule val imageLoaderRule = FakeImageLoaderRule()

  private val titles = List(3) { Title("tt$it", "Title $it") }

  @Test
  fun `shows every title`() {
    composeTestRule.setContent { TitlesScreen(TitlesUiState.Success(titles), onOpen = {}) }

    titles.forEach { composeTestRule.onNodeWithText(it.name).assertIsDisplayed() }
  }

  @Test
  fun `focuses the first title`() {
    composeTestRule.setContent { TitlesScreen(TitlesUiState.Success(titles), onOpen = {}) }

    composeTestRule.onNodeWithText("Title 0").assertIsFocused()
  }

  @Test
  fun `select opens the focused title`() {
    var opened: String? = null
    composeTestRule.setContent {
      TitlesScreen(TitlesUiState.Success(titles), onOpen = { opened = it })
    }

    composeTestRule.onRoot().performKeyInput {
      pressKey(Key.DirectionDown)
      pressKey(Key.DirectionCenter)
    }

    assertEquals("tt1", opened)
  }

  @Test
  fun `restores focus to the last focused title`() {
    val restorationTester = StateRestorationTester(composeTestRule)
    restorationTester.setContent { TitlesScreen(TitlesUiState.Success(titles), onOpen = {}) }
    composeTestRule.onRoot().performKeyInput {
      pressKey(Key.DirectionDown)
      pressKey(Key.DirectionDown)
    }

    restorationTester.emulateSavedInstanceStateRestore()

    composeTestRule.onNodeWithText("Title 2").assertIsFocused()
  }
}
```
