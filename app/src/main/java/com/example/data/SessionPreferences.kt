package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.alcoveDataStore by preferencesDataStore(name = "alcove_preferences")

class SessionPreferences(private val context: Context) {
  private val keyActiveEmail = stringPreferencesKey("active_user_email")
  private val keyThemeMode = stringPreferencesKey("theme_mode")

  val activeUserEmail: Flow<String?> =
    context.alcoveDataStore.data.map { prefs -> prefs[keyActiveEmail]?.ifBlank { null } }

  val themeMode: Flow<ThemeMode> =
    context.alcoveDataStore.data.map { prefs ->
      val raw = prefs[keyThemeMode]
      ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

  suspend fun setActiveUserEmail(email: String?) {
    context.alcoveDataStore.edit { prefs ->
      if (email.isNullOrBlank()) {
        prefs.remove(keyActiveEmail)
      } else {
        prefs[keyActiveEmail] = email.lowercase()
      }
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.alcoveDataStore.edit { prefs -> prefs[keyThemeMode] = mode.name }
  }
}
