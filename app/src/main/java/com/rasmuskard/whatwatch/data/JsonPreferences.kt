package com.rasmuskard.whatwatch.data

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.serialization.json.Json

/**
 * The value stored as JSON under [key], or null when none is stored or it can no longer be read.
 */
internal inline fun <reified T> SharedPreferences.readJson(json: Json, key: String): T? =
    getString(key, null)?.let { stored ->
      runCatching { json.decodeFromString<T>(stored) }.getOrNull()
    }

/** Stores [value] as JSON under [key]. */
internal inline fun <reified T> SharedPreferences.writeJson(json: Json, key: String, value: T) =
    edit {
      putString(key, json.encodeToString(value))
    }
