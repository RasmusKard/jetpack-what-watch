package com.rasmuskard.whatwatch.ui.specimen

import androidx.activity.compose.LocalActivity
import com.rasmuskard.whatwatch.ui.trailer.TrailerRoute

/** Plays the trailer at the intent's `url` extra. */
class TrailerSpecimenActivity :
    SpecimenActivity(
        {
          val activity = requireNotNull(LocalActivity.current)
          TrailerRoute(activity.intent.getStringExtra("url").orEmpty(), onDone = activity::finish)
        },
    )
