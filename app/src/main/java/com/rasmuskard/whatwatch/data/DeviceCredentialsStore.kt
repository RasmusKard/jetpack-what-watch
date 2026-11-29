package com.rasmuskard.whatwatch.data

import android.content.SharedPreferences
import java.util.UUID
import kotlinx.serialization.Serializable

/** The id this device logs in to the title server with: 32 lowercase hex characters. */
@Serializable @JvmInline value class DeviceId(val value: String)

/** A login token the title server gave this device, sent as a bearer token. */
@JvmInline
value class AuthToken(val value: String) {
  /** Leaves the token itself out, so it does not end up in logs or test failures. */
  override fun toString(): String = "AuthToken(…)"
}

/** The id and login token that identify this device to the title server. */
interface DeviceCredentialsStore {
  /** The device's id, generated on the first call and kept for as long as the app's data lives. */
  fun deviceId(): DeviceId

  /** The current login token, or null before the first login or after it was cleared. */
  fun token(): AuthToken?

  /** Stores [token] as this device's login token, or clears it when null. Never changes the id. */
  fun setToken(token: AuthToken?)
}

class SharedPreferencesDeviceCredentialsStore(
    private val preferences: SharedPreferences,
) : DeviceCredentialsStore {
  override fun deviceId(): DeviceId {
    preferences.getString(DEVICE_ID_KEY, null)?.let {
      return DeviceId(it)
    }
    val generated = UUID.randomUUID().toString().replace("-", "")
    preferences.edit().putString(DEVICE_ID_KEY, generated).apply()
    return DeviceId(generated)
  }

  override fun token(): AuthToken? = preferences.getString(TOKEN_KEY, null)?.let(::AuthToken)

  override fun setToken(token: AuthToken?) {
    preferences
        .edit()
        .apply {
          if (token == null) remove(TOKEN_KEY) else putString(TOKEN_KEY, token.value)
        }
        .apply()
  }
}

private const val DEVICE_ID_KEY = "device_id"
private const val TOKEN_KEY = "token"
