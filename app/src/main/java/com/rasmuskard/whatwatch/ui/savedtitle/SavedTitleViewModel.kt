package com.rasmuskard.whatwatch.ui.savedtitle

import androidx.lifecycle.ViewModel
import com.rasmuskard.whatwatch.data.Mark
import com.rasmuskard.whatwatch.data.Marks
import com.rasmuskard.whatwatch.data.MarksRepository
import com.rasmuskard.whatwatch.data.TitleId
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

@HiltViewModel
class SavedTitleViewModel @Inject constructor(private val marksRepository: MarksRepository) :
    ViewModel() {
  val marks: StateFlow<Marks> = marksRepository.marks

  /** Puts [mark] on the title [id], or takes it off when it is on. */
  fun toggle(mark: Mark, id: TitleId) = marksRepository.toggle(mark, id)
}
