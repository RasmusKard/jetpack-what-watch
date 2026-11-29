package com.rasmuskard.whatwatch.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceCredentialsStoreTest {
  private val preferences =
      ApplicationProvider.getApplicationContext<Context>()
          .getSharedPreferences("device_credentials_test", Context.MODE_PRIVATE)

  @Before
  fun clearStorage() {
    preferences.edit().clear().commit()
  }

  @Test
  fun `generates one 32-character lowercase hex id and keeps it`() {
    val id = SharedPreferencesDeviceCredentialsStore(preferences).deviceId()

    assertTrue(id.value, id.value.matches(Regex("[0-9a-f]{32}")))
    assertEquals(id, SharedPreferencesDeviceCredentialsStore(preferences).deviceId())
  }

  @Test
  fun `stores and replaces the token without changing the id`() {
    val store = SharedPreferencesDeviceCredentialsStore(preferences)
    val id = store.deviceId()

    store.setToken(AuthToken("first"))
    assertEquals(AuthToken("first"), SharedPreferencesDeviceCredentialsStore(preferences).token())

    store.setToken(AuthToken("second"))
    assertEquals(AuthToken("second"), store.token())

    store.setToken(null)
    assertNull(store.token())
    assertEquals(id, store.deviceId())
  }
}
