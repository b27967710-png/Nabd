package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.WaslPalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.waslDataStore: DataStore<Preferences> by preferencesDataStore(name = "wasl_prefs")

data class WaslSettings(
    val palette: WaslPalette = WaslPalette.ROYAL_INDIGO,
    val darkTheme: Boolean = false,
    val focusMode: Boolean = false,
    val vaultPinHash: String = ""
) {
    val hasVaultPin: Boolean get() = vaultPinHash.isNotEmpty()
}

class PreferencesManager(private val context: Context) {
    private val paletteKey = stringPreferencesKey("theme_palette")
    private val darkModeKey = booleanPreferencesKey("dark_mode")
    private val focusModeKey = booleanPreferencesKey("focus_mode")
    private val vaultPinHashKey = stringPreferencesKey("vault_pin_hash")

    val settingsFlow: Flow<WaslSettings> = context.waslDataStore.data.map { prefs ->
        val paletteRaw = prefs[paletteKey] ?: WaslPalette.ROYAL_INDIGO.key
        val palette = WaslPalette.entries.firstOrNull { it.key == paletteRaw }
            ?: WaslPalette.ROYAL_INDIGO
        WaslSettings(
            palette = palette,
            darkTheme = prefs[darkModeKey] ?: false,
            focusMode = prefs[focusModeKey] ?: false,
            vaultPinHash = prefs[vaultPinHashKey] ?: ""
        )
    }

    suspend fun setPalette(palette: WaslPalette) {
        context.waslDataStore.edit { prefs -> prefs[paletteKey] = palette.key }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.waslDataStore.edit { prefs -> prefs[darkModeKey] = enabled }
    }

    suspend fun setFocusMode(enabled: Boolean) {
        context.waslDataStore.edit { prefs -> prefs[focusModeKey] = enabled }
    }

    suspend fun setVaultPin(pin: String) {
        val hash = if (pin.isBlank()) "" else sha256(pin)
        context.waslDataStore.edit { prefs -> prefs[vaultPinHashKey] = hash }
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return true
        return sha256(pin) == storedHash
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
