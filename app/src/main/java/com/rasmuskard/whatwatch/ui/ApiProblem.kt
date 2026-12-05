package com.rasmuskard.whatwatch.ui

import androidx.annotation.StringRes
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.ApiError

/** What went wrong, as one full sentence. */
internal val ApiError.problem: Int
  @StringRes
  get() =
      when (this) {
        ApiError.Unreachable -> R.string.problem_unreachable
        ApiError.RateLimited -> R.string.problem_rate_limited
        ApiError.Unexpected -> R.string.problem_unexpected
      }

/** What the viewer can do about [problem], as one full sentence, or null where nothing helps. */
internal val ApiError.advice: Int?
  @StringRes
  get() =
      when (this) {
        ApiError.Unreachable -> R.string.problem_unreachable_advice
        ApiError.RateLimited -> R.string.problem_rate_limited_advice
        ApiError.Unexpected -> null
      }
