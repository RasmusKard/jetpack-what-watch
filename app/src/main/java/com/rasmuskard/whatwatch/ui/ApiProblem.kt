package com.rasmuskard.whatwatch.ui

import androidx.annotation.StringRes
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.ApiError

/** What went wrong, and what the viewer can do where something helps, as full sentences. */
internal val ApiError.problem: Int
  @StringRes
  get() =
      when (this) {
        ApiError.Unreachable -> R.string.problem_unreachable
        ApiError.RateLimited -> R.string.problem_rate_limited
        ApiError.Unexpected -> R.string.problem_unexpected
      }
