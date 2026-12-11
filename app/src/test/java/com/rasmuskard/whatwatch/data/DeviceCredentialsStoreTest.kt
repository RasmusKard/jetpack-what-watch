package com.rasmuskard.whatwatch.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceCredentialsStoreTest {
  private val preferences =
      ApplicationProvider.getApplicationContext<Context>()
          .getSharedPreferences("account_test", Context.MODE_PRIVATE)

  @Before
  fun clearStorage() {
    preferences.edit().clear().commit()
  }

  @Test
  fun `returns the id it was given and stores, replaces and clears the token`() {
    val id = DeviceId("0123456789abcdef")
    val store = SharedPreferencesDeviceCredentialsStore(id, preferences)

    store.setToken(AuthToken("first"))
    assertEquals(
        AuthToken("first"),
        SharedPreferencesDeviceCredentialsStore(id, preferences).token(),
    )

    store.setToken(AuthToken("second"))
    assertEquals(AuthToken("second"), store.token())

    store.setToken(null)
    assertNull(store.token())
    assertEquals(id, store.deviceId())
  }
}
