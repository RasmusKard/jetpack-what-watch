package com.rasmuskard.whatwatch.update

import android.app.Application
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.AppVersion
import com.rasmuskard.whatwatch.data.FakeReleaseRepository
import com.rasmuskard.whatwatch.data.NewerRelease
import com.rasmuskard.whatwatch.data.Release
import com.rasmuskard.whatwatch.data.ReleaseNotes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow

@RunWith(AndroidJUnit4::class)
@Config(shadows = [RecordingSession::class])
class AppUpdaterTest {
  @get:Rule val server = MockWebServer()

  private val application = ApplicationProvider.getApplicationContext<Application>()
  private val installer = application.packageManager.packageInstaller
  private val scope = CoroutineScope(Job() + Dispatchers.Unconfined)
  private val release =
      NewerRelease(
          Release(AppVersion(0, 2, 0), server.url("/app-release.apk")),
          installed = AppVersion(0, 1, 0),
          ReleaseNotes(),
      )
  private val releases = FakeReleaseRepository(ApiResult.Success(release))
  private val updater = testAppUpdater(releases, scope)

  @Test
  fun `a newer release from the check is ready to install`() {
    assertEquals(AvailableUpdate(release, InstallState.NotStarted), updater.state.value)
  }

  @Test
  fun `a failed check gives no update`() {
    val failed = testAppUpdater(FakeReleaseRepository(ApiResult.Failure(ApiError.RateLimited)))

    assertNull(failed.state.value)
  }

  @Test
  fun `a failed check after a found release keeps the update`() {
    releases.result = ApiResult.Failure(ApiError.Unreachable)

    updater.check()

    assertEquals(AvailableUpdate(release, InstallState.NotStarted), updater.state.value)
  }

  @Test
  fun `a check that finds no newer release drops the update`() {
    releases.result = ApiResult.Success(null)

    updater.check()

    assertNull(updater.state.value)
  }

  @Test
  fun `a check that finds the same release keeps its install state`() {
    installCommitted()
    updater.onInstallStatus(status(PackageInstaller.STATUS_FAILURE_INVALID))

    updater.check()

    assertEquals(AvailableUpdate(release, InstallState.Failed), updater.state.value)
  }

  @Test
  fun `a check during an install keeps the release being installed`() {
    installCommitted()
    val later = release.copy(latest = release.latest.copy(version = AppVersion(0, 3, 0)))
    releases.result = ApiResult.Success(later)

    updater.check()

    assertEquals(AvailableUpdate(release, InstallState.InProgress), updater.state.value)
  }

  @Test
  fun `install writes the downloaded APK into a session, commits it and waits for Android`() {
    val apk = ByteArray(200_000) { (it % 251).toByte() }
    server.enqueue(MockResponse().setBody(Buffer().write(apk)))

    installAndWait()

    val session = Shadow.extract<RecordingSession>(installer.openSession(onlySessionId()))
    assertArrayEquals(apk, session.written.toByteArray())
    assertTrue(session.committed)
    assertEquals("/app-release.apk", server.takeRequest().path)
    assertEquals(InstallState.InProgress, updater.state.value?.install)
  }

  @Test
  fun `a second press while installing downloads nothing more`() {
    server.enqueue(MockResponse().setBody("apk"))

    updater.install()
    installAndWait()

    assertEquals(1, server.requestCount)
  }

  @Test
  fun `a 500 from the download abandons the session and fails`() {
    server.enqueue(MockResponse().setResponseCode(500))

    installAndWait()

    assertEquals(emptyList<PackageInstaller.SessionInfo>(), installer.mySessions)
    assertEquals(InstallState.Failed, updater.state.value?.install)
  }

  @Test
  fun `a connection dropped during the download abandons the session and fails`() {
    server.enqueue(
        MockResponse()
            .setBody(Buffer().write(ByteArray(200_000)))
            .setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY),
    )

    installAndWait()

    assertEquals(emptyList<PackageInstaller.SessionInfo>(), installer.mySessions)
    assertEquals(InstallState.Failed, updater.state.value?.install)
  }

  @Test
  fun `Cancel on Android's dialog makes the update ready again, with no failure`() {
    installCommitted()

    updater.onInstallStatus(status(PackageInstaller.STATUS_FAILURE_ABORTED))

    assertEquals(AvailableUpdate(release, InstallState.NotStarted), updater.state.value)
  }

  @Test
  fun `a failed install fails the update, and it can be tried again`() {
    installCommitted()

    updater.onInstallStatus(status(PackageInstaller.STATUS_FAILURE_INVALID))
    assertEquals(InstallState.Failed, updater.state.value?.install)

    server.enqueue(MockResponse().setBody("apk"))
    installAndWait()
    assertEquals(2, server.requestCount)
  }

  @Test
  fun `when Android needs the viewer, opens its dialog and makes the update installable again`() {
    installCommitted()
    val confirm = Intent("android.content.pm.action.CONFIRM_INSTALL").setPackage("installer")

    updater.onInstallStatus(
        status(PackageInstaller.STATUS_PENDING_USER_ACTION).putExtra(Intent.EXTRA_INTENT, confirm),
    )

    val started = shadowOf(application).nextStartedActivity
    assertEquals(confirm.action, started.action)
    assertEquals(confirm.`package`, started.`package`)
    assertTrue(started.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    assertEquals(AvailableUpdate(release, InstallState.NotStarted), updater.state.value)
  }

  @Test
  fun `when Android needs the viewer but gives no dialog, the update can be installed again`() {
    installCommitted()

    updater.onInstallStatus(status(PackageInstaller.STATUS_PENDING_USER_ACTION))

    server.enqueue(MockResponse().setBody("apk"))
    installAndWait()
    assertEquals(2, server.requestCount)
  }

  private fun installCommitted() {
    server.enqueue(MockResponse().setBody("apk"))
    installAndWait()
  }

  private fun installAndWait() {
    updater.install()
    runBlocking { scope.coroutineContext.job.children.toList().joinAll() }
  }

  private fun onlySessionId() = installer.mySessions.single().sessionId

  private fun status(code: Int) = Intent().putExtra(PackageInstaller.EXTRA_STATUS, code)
}
