# Compose for TV examples

Each example applies the rules named in its heading. The examples compile against this repo's version catalog. Imports from the app's own packages are left out: `R` and `WhileUiSubscribed` (in `ui`).

After changing this file, run `python3 -I .claude/skills/compose-tv/scripts/check_snippets.py . .claude/skills/compose-tv/references/examples.md com.rasmuskard.whatwatch` from the repo root. It compiles, format-checks, lints and tests every snippet. If it fails on a missing file under `app/build/generated/ksp`, another Gradle build of this checkout ran at the same time, such as an IDE or the Kotlin language server: stop that build, or run the script in a fresh clone.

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

## Route, screen and initial focus (S2, F1)

The focus request sits in `TitleList`, which is composed only once titles exist.

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
      TitlesUiState.Loading -> Text(stringResource(R.string.loading_titles))
      is TitlesUiState.Success -> TitleList(state.titles, onOpen)
    }
  }
}

@Composable
private fun TitleList(titles: List<Title>, onOpen: (String) -> Unit) {
  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(Unit) { focusRequester.requestFocus() }
  Column {
    titles.forEachIndexed { index, title ->
      Button(
          onClick = { onOpen(title.id) },
          modifier = if (index == 0) Modifier.focusRequester(focusRequester) else Modifier,
      ) {
        Text(title.name)
      }
    }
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

## Screen test in keyboard input mode (T1, T2, T3)

```kotlin
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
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
}
```
