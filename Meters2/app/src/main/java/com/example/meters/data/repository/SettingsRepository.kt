package com.example.meters.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val backupEmail: String = "",
    val landlord: String = "",
    val landlordRepresentative: String = ""
)

class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadSettings(): AppSettings {
        val email = prefs.getString(KEY_EMAIL, "") ?: ""
        val landlord = prefs.getString(KEY_LANDLORD, null)
            ?: prefs.getString(LEGACY_KEY_LANDLORD, "") ?: ""
        val representative = prefs.getString(KEY_REPRESENTATIVE, null)
            ?: prefs.getString(LEGACY_KEY_REPRESENTATIVE, "") ?: ""
        return AppSettings(
            backupEmail = email,
            landlord = landlord,
            landlordRepresentative = representative
        )
    }

    fun saveSettings(backupEmail: String, landlord: String, landlordRepresentative: String) {
        prefs.edit()
            .putString(KEY_EMAIL, backupEmail.trim())
            .putString(KEY_LANDLORD, landlord.trim())
            .putString(KEY_REPRESENTATIVE, landlordRepresentative.trim())
            .apply()
        _settings.value = AppSettings(
            backupEmail = backupEmail.trim(),
            landlord = landlord.trim(),
            landlordRepresentative = landlordRepresentative.trim()
        )
    }

    fun saveActSigners(landlord: String, landlordRepresentative: String) {
        val current = _settings.value
        saveSettings(current.backupEmail, landlord, landlordRepresentative)
    }

    companion object {
        private const val KEY_EMAIL = "backup_email"
        private const val KEY_LANDLORD = "landlord"
        private const val KEY_REPRESENTATIVE = "landlord_representative"
        private const val LEGACY_KEY_LANDLORD = "landlord_name"
        private const val LEGACY_KEY_REPRESENTATIVE = "representative_name"
    }
}