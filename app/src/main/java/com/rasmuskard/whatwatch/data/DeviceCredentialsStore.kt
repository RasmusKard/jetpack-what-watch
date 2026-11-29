package com.rasmuskard.whatwatch.data

import android.content.SharedPreferences
import java.util.UUID

/** The id and login token that identify this device to the title server. */
interface DeviceCredentialsStore {
  /**
   * The device's id: 32 lowercase hex characters, generated on the first call and kept for as long
   * as the app's data lives.
   */
  fun deviceId(): String

  /** The current login token, or null before the first login or after it was cleared. */
  fun token(): String?

  /** Stores [token] as this device's login token, or clears it when null. Never changes the id. */
  fun setToken(token: String?)
}

class SharedPreferencesDeviceCredentialsStore(
    private val preferences: SharedPreferences,
) : DeviceCredentialsStore {
  override fun deviceId(): String {
    preferences.getString(DEVICE_ID_KEY, null)?.let {
      return it
    }
    val generated = UUID.randomUUID().toString().replace("-", "")
    preferences.edit().putString(DEVICE_ID_KEY, generated).apply()
    return generated
  }

  override fun token(): String? = preferences.getString(TOKEN_KEY, null)

  override fun setToken(token: String?) {
    preferences
        .edit()
        .apply {
          if (token == null) remove(TOKEN_KEY) else putString(TOKEN_KEY, token)
        }
        .apply()
  }
}

private const val DEVICE_ID_KEY = "device_id"
private const val TOKEN_KEY = "token"
