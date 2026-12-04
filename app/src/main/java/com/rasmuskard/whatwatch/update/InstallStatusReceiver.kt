package com.rasmuskard.whatwatch.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class InstallStatusReceiver : BroadcastReceiver() {
  @Inject lateinit var updater: AppUpdater

  override fun onReceive(context: Context, intent: Intent) = updater.onInstallStatus(intent)
}
