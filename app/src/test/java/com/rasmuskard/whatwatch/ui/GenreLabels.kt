package com.rasmuskard.whatwatch.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.rasmuskard.whatwatch.data.Genre

val Genre.shownName: String
  get() = ApplicationProvider.getApplicationContext<Context>().getString(label)
