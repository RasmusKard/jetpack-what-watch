package com.rasmuskard.whatwatch.update

import androidx.test.core.app.ApplicationProvider
import com.rasmuskard.whatwatch.data.DataModule
import com.rasmuskard.whatwatch.data.FakeReleaseRepository
import com.rasmuskard.whatwatch.data.ReleaseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/** An updater on the Robolectric application whose first check answers before this returns. */
fun testAppUpdater(
    releases: ReleaseRepository = FakeReleaseRepository(),
    scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined),
) =
    AppUpdater(
            ApplicationProvider.getApplicationContext(),
            releases,
            DataModule.okHttpClient(),
            scope,
        )
        .apply { check() }
