package com.rasmuskard.whatwatch.update

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageInstaller
import android.os.Build
import androidx.core.app.PendingIntentCompat
import androidx.core.content.IntentCompat
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.NewerRelease
import com.rasmuskard.whatwatch.data.ReleaseRepository
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

data class AvailableUpdate(
    val release: NewerRelease,
    val install: InstallState = InstallState.NotStarted,
)

enum class InstallState {
  NotStarted,
  InProgress,
  Failed,
}

/**
 * Checks on request whether a newer release is out, and installs it on request. Android stops the
 * app when the install succeeds. From Android 12 the install asks for no confirmation where Android
 * allows that; otherwise Android shows its own confirm dialog.
 */
class AppUpdater(
    private val context: Context,
    private val releases: ReleaseRepository,
    private val client: OkHttpClient,
    private val scope: CoroutineScope,
) {
  private val update = MutableStateFlow<AvailableUpdate?>(null)

  /** The newer release; null when there is none, or it is not known yet. */
  val state: StateFlow<AvailableUpdate?> = update.asStateFlow()

  /**
   * Looks for a newer release. A failed check, or one that finds the release already shown, keeps
   * the update and its install state; so does any check while an install is in progress.
   */
  fun check() {
    scope.launch {
      val found = releases.newerRelease() as? ApiResult.Success ?: return@launch
      update.update { current ->
        if (current?.install == InstallState.InProgress || current?.release == found.value) current
        else found.value?.let(::AvailableUpdate)
      }
    }
  }

  fun install() {
    val available = update.value?.takeIf { it.install != InstallState.InProgress } ?: return
    update.value = available.copy(install = InstallState.InProgress)
    scope.launch {
      try {
        withContext(Dispatchers.IO) { downloadAndCommit(available.release.latest.apkUrl) }
      } catch (_: IOException) {
        update.value = available.copy(install = InstallState.Failed)
      }
    }
  }

  /**
   * Handles the install status that Android sends to [InstallStatusReceiver]. Once Android's
   * confirm dialog opens, the update is installable again, since a viewer who leaves the dialog
   * with Home gets no further status.
   */
  fun onInstallStatus(intent: Intent) {
    val after =
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
          PackageInstaller.STATUS_SUCCESS -> return
          PackageInstaller.STATUS_PENDING_USER_ACTION -> {
            IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)?.let {
              context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            InstallState.NotStarted
          }
          PackageInstaller.STATUS_FAILURE_ABORTED -> InstallState.NotStarted
          else -> InstallState.Failed
        }
    update.update { it?.copy(install = after) }
  }

  private fun downloadAndCommit(apkUrl: HttpUrl) {
    val installer = context.packageManager.packageInstaller
    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
    }
    installer.openSession(installer.createSession(params)).use { session ->
      try {
        download(apkUrl, session)
      } catch (e: IOException) {
        session.abandon()
        throw e
      }
      session.commit(statusReceiver())
    }
  }

  private fun download(apkUrl: HttpUrl, session: PackageInstaller.Session) {
    client.newCall(Request.Builder().url(apkUrl).build()).execute().use { response ->
      if (!response.isSuccessful) throw IOException("Download answered ${response.code}")
      val body = checkNotNull(response.body)
      session.openWrite("base.apk", 0, body.contentLength()).use { out ->
        body.byteStream().copyTo(out)
        session.fsync(out)
      }
    }
  }

  private fun statusReceiver(): IntentSender =
      checkNotNull(
              PendingIntentCompat.getBroadcast(
                  context,
                  0,
                  Intent(context, InstallStatusReceiver::class.java),
                  0,
                  true,
              ),
          )
          .intentSender
}
