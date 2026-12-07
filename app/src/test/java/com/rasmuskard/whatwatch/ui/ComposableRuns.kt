package com.rasmuskard.whatwatch.ui

import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.ui.test.junit4.ComposeTestRule
import org.junit.rules.ExternalResource

private const val APP_PACKAGE = "com.rasmuskard.whatwatch."

/**
 * Counts the app's composables that run, so a test can assert what an interaction recomposes. A
 * composable that is skipped does not run and is not counted. Lambdas are not counted.
 */
@OptIn(InternalComposeTracingApi::class)
class ComposableRuns : ExternalResource() {
  private val runs = mutableMapOf<String, Int>()
  private var recording = false

  private val tracer =
      object : CompositionTracer {
        override fun traceEventStart(key: Int, dirty1: Int, dirty2: Int, info: String) {
          if (!recording || !info.startsWith(APP_PACKAGE)) return
          val name = info.substringBefore(" (").substringAfterLast('.')
          if ('<' !in name) runs.merge(name, 1, Int::plus)
        }

        override fun traceEventEnd() = Unit

        override fun isTraceInProgress() = true
      }

  override fun before() = Composer.setTracer(tracer)

  override fun after() = Composer.setTracer(null)

  /**
   * How many times each composable ran from [action] until [rule] is idle again, by function name.
   */
  fun during(rule: ComposeTestRule, action: () -> Unit): Map<String, Int> {
    rule.waitForIdle()
    runs.clear()
    recording = true
    try {
      action()
      rule.waitForIdle()
    } finally {
      recording = false
    }
    return runs.toMap()
  }
}
