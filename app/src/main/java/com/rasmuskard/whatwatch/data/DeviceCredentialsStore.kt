package com.rasmuskard.whatwatch.data

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.serialization.Serializable

/**
 * The id this device logs in to the title server with: the device's Android ID for this app's
 * signing key, 16 lowercase hex characters. It survives reinstalls and changes on a factory reset.
 */
@Serializable @JvmInline value class DeviceId(val value: String)

/** A login token the title server gave this device, sent as a bearer token. */
@JvmInline
value class AuthToken(val value: String) {
  /** Leaves the token itself out, so it does not end up in logs or test failures. */
  override fun toString(): String = "AuthToken(…)"
}

/** The id and login token that identify this device to the title server. */
interface DeviceCredentialsStore {
  fun deviceId(): DeviceId

  /** The current login token, or null before the first login or after it was cleared. */
  fun token(): AuthToken?

  /** Stores [token] as this device's login token, or clears it when null. Never changes the id. */
  fun setToken(token: AuthToken?)
}

class SharedPreferencesDeviceCredentialsStore(
    private val deviceId: DeviceId,
    private val preferences: SharedPreferences,
) : DeviceCredentialsStore {
  override fun deviceId(): DeviceId = deviceId

  override fun token(): AuthToken? = preferences.getString(TOKEN_KEY, null)?.let(::AuthToken)

  override fun setToken(token: AuthToken?) {
    preferences.edit { if (token == null) remove(TOKEN_KEY) else putString(TOKEN_KEY, token.value) }
  }
}

private const val TOKEN_KEY = "token"
