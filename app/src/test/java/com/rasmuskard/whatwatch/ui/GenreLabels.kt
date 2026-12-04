package com.rasmuskard.whatwatch.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.rasmuskard.whatwatch.data.Genre

/** The name the app shows for this genre in the test's locale. */
val Genre.shownName: String
  get() = ApplicationProvider.getApplicationContext<Context>().getString(label)
