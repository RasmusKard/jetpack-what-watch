package com.rasmuskard.whatwatch.ui.specimen

import androidx.activity.compose.LocalActivity
import com.rasmuskard.whatwatch.ui.trailer.Trailer
import com.rasmuskard.whatwatch.ui.trailer.TrailerRoute
import com.rasmuskard.whatwatch.ui.trailer.rememberWarmPlayer

/** Plays the trailer at the intent's `url` extra, titled by its `name` and `year` extras. */
class TrailerSpecimenActivity :
    SpecimenActivity(
        {
          val intent = requireNotNull(LocalActivity.current).intent
          val trailer =
              Trailer(
                  intent.getStringExtra("url").orEmpty(),
                  intent.getStringExtra("name") ?: SAMPLE_NAME,
                  intent.getIntExtra("year", SAMPLE_YEAR),
              )
          TrailerRoute(
              trailer,
              rememberWarmPlayer(),
              onDone = requireNotNull(LocalActivity.current)::finish,
          )
        },
    )

private const val SAMPLE_NAME = "The Shawshank Redemption"
private const val SAMPLE_YEAR = 1994
