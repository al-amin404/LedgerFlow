package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BackupFrequency
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.ledgerDataStore: DataStore<Preferences> by preferencesDataStore(name = "ledgerflow_prefs")

data class UserPreferences(
    val userName: String = "Personal Account",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val biometricLockEnabled: Boolean = false,
    val currencySymbol: String = "$",
    val backupFrequency: BackupFrequency = BackupFrequency.MANUAL,
    val connectedDriveEmail: String? = null,
    val lastBackupTimestampMillis: Long? = null,
    val lastBackupStatus: String? = null
)

class UserPreferencesRepository(private val context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val BACKUP_FREQUENCY = stringPreferencesKey("backup_frequency")
        val DRIVE_EMAIL = stringPreferencesKey("drive_email")
        val LAST_BACKUP_TS = longPreferencesKey("last_backup_ts")
        val LAST_BACKUP_STATUS = stringPreferencesKey("last_backup_status")
    }

    val preferencesFlow: Flow<UserPreferences> = appContext.ledgerDataStore.data.map { prefs ->
        UserPreferences(
            userName = prefs[Keys.USER_NAME] ?: "Personal Account",
            themeMode = ThemeMode.fromRaw(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name),
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "$",
            backupFrequency = BackupFrequency.fromRaw(prefs[Keys.BACKUP_FREQUENCY] ?: BackupFrequency.MANUAL.name),
            connectedDriveEmail = prefs[Keys.DRIVE_EMAIL],
            lastBackupTimestampMillis = prefs[Keys.LAST_BACKUP_TS],
            lastBackupStatus = prefs[Keys.LAST_BACKUP_STATUS]
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun setUserName(name: String) {
        val clean = name.trim().ifEmpty { "Personal Account" }
        appContext.ledgerDataStore.edit { it[Keys.USER_NAME] = clean }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        appContext.ledgerDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        appContext.ledgerDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        val clean = symbol.trim().ifEmpty { "$" }
        appContext.ledgerDataStore.edit { it[Keys.CURRENCY_SYMBOL] = clean }
    }

    suspend fun setBackupFrequency(frequency: BackupFrequency) {
        appContext.ledgerDataStore.edit { it[Keys.BACKUP_FREQUENCY] = frequency.name }
    }

    suspend fun setConnectedDriveEmail(email: String?) {
        appContext.ledgerDataStore.edit {
            if (email.isNullOrBlank()) it.remove(Keys.DRIVE_EMAIL)
            else it[Keys.DRIVE_EMAIL] = email
        }
    }

    suspend fun updateBackupResult(timestampMillis: Long, status: String) {
        appContext.ledgerDataStore.edit {
            it[Keys.LAST_BACKUP_TS] = timestampMillis
            it[Keys.LAST_BACKUP_STATUS] = status
        }
    }
}
