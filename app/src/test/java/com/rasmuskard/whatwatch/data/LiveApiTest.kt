package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

class LiveApiTest {
  @Before
  fun requireLiveApiFlag() {
    assumeTrue("Runs only with -PliveApi", System.getProperty("liveApi").toBoolean())
  }

  @Test
  fun `production returns random titles`() = runTest {
    val repository =
        ApiTitleRepository(DataModule.okHttpClient(), DataModule.json(), DataModule.apiBaseUrl())

    val result = repository.randomTitles()

    assertTrue("Got $result", result is ApiResult.Success && result.value.isNotEmpty())
  }
}
