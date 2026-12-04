package com.rasmuskard.whatwatch.update

import android.content.IntentSender
import android.content.pm.PackageInstaller
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowPackageInstaller

/** Keeps the bytes written to an install session, which Robolectric's own shadow drops. */
@Implements(PackageInstaller.Session::class)
class RecordingSession : ShadowPackageInstaller.ShadowSession() {
  val written = ByteArrayOutputStream()
  var committed = false
    private set

  @Implementation
  override fun openWrite(name: String, offsetBytes: Long, lengthBytes: Long): OutputStream = written

  @Implementation
  override fun commit(statusReceiver: IntentSender) {
    committed = true
  }
}
