package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.ledgerDataStore: DataStore<Preferences> by preferencesDataStore(name = "ledgerflow_prefs")

data class UserPreferences(
    val userName: String = "Personal Account",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val biometricLockEnabled: Boolean = false,
    val currencySymbol: String = "$",
    val autoSyncEnabled: Boolean = true,
    val deviceId: String = "",
    val lastLocalMutationMillis: Long = 0L,
    val lastSyncedCloudExportMillis: Long = 0L,
    val connectedDriveEmail: String? = null,
    val lastBackupTimestampMillis: Long? = null,
    val lastBackupStatus: String? = null,
    val quickLogDefaultsSeeded: Boolean = false,
    val showRecentInQuickLog: Boolean = true,
    val hideBalances: Boolean = false
) {
    val hasPendingLocalChanges: Boolean
        get() = lastLocalMutationMillis > lastSyncedCloudExportMillis
}

class UserPreferencesRepository(private val context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val AUTO_SYNC_ENABLED = booleanPreferencesKey("auto_sync_enabled")
        val DEVICE_ID = stringPreferencesKey("device_id")
        val LAST_LOCAL_MUTATION = longPreferencesKey("last_local_mutation_ts")
        val LAST_SYNCED_CLOUD_EXPORT = longPreferencesKey("last_synced_cloud_export_ts")
        val DRIVE_EMAIL = stringPreferencesKey("drive_email")
        val LAST_BACKUP_TS = longPreferencesKey("last_backup_ts")
        val LAST_BACKUP_STATUS = stringPreferencesKey("last_backup_status")
        val QUICK_LOG_DEFAULTS_SEEDED = booleanPreferencesKey("quick_log_defaults_seeded")
        val SHOW_RECENT_IN_QUICK_LOG = booleanPreferencesKey("show_recent_in_quick_log")
        val HIDE_BALANCES = booleanPreferencesKey("hide_balances")
    }

    val preferencesFlow: Flow<UserPreferences> = appContext.ledgerDataStore.data.map { prefs ->
        val driveEmail = prefs[Keys.DRIVE_EMAIL]
        UserPreferences(
            userName = prefs[Keys.USER_NAME] ?: "Personal Account",
            themeMode = ThemeMode.fromRaw(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name),
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "$",
            autoSyncEnabled = prefs[Keys.AUTO_SYNC_ENABLED] ?: !driveEmail.isNullOrBlank(),
            deviceId = prefs[Keys.DEVICE_ID] ?: "",
            lastLocalMutationMillis = prefs[Keys.LAST_LOCAL_MUTATION] ?: 0L,
            lastSyncedCloudExportMillis = prefs[Keys.LAST_SYNCED_CLOUD_EXPORT] ?: 0L,
            connectedDriveEmail = driveEmail,
            lastBackupTimestampMillis = prefs[Keys.LAST_BACKUP_TS],
            lastBackupStatus = prefs[Keys.LAST_BACKUP_STATUS],
            quickLogDefaultsSeeded = prefs[Keys.QUICK_LOG_DEFAULTS_SEEDED] ?: false,
            showRecentInQuickLog = prefs[Keys.SHOW_RECENT_IN_QUICK_LOG] ?: true,
            hideBalances = prefs[Keys.HIDE_BALANCES] ?: false
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun ensureDeviceId(): String {
        val current = getSnapshot().deviceId
        if (current.isNotBlank()) return current
        val generated = UUID.randomUUID().toString()
        appContext.ledgerDataStore.edit { prefs ->
            if (prefs[Keys.DEVICE_ID].isNullOrBlank()) {
                prefs[Keys.DEVICE_ID] = generated
            }
        }
        return getSnapshot().deviceId.ifBlank { generated }
    }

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

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        appContext.ledgerDataStore.edit { it[Keys.AUTO_SYNC_ENABLED] = enabled }
    }

    suspend fun markQuickLogDefaultsSeeded() {
        appContext.ledgerDataStore.edit { it[Keys.QUICK_LOG_DEFAULTS_SEEDED] = true }
    }

    suspend fun setShowRecentInQuickLog(enabled: Boolean) {
        appContext.ledgerDataStore.edit { it[Keys.SHOW_RECENT_IN_QUICK_LOG] = enabled }
    }

    suspend fun setHideBalances(enabled: Boolean) {
        appContext.ledgerDataStore.edit { it[Keys.HIDE_BALANCES] = enabled }
    }

    suspend fun setConnectedDriveEmail(email: String?) {
        appContext.ledgerDataStore.edit {
            if (email.isNullOrBlank()) it.remove(Keys.DRIVE_EMAIL)
            else it[Keys.DRIVE_EMAIL] = email
        }
    }

    suspend fun markLocalMutation(timestampMillis: Long = System.currentTimeMillis()) {
        appContext.ledgerDataStore.edit { prefs ->
            val currentSynced = prefs[Keys.LAST_SYNCED_CLOUD_EXPORT] ?: 0L
            itAssignMax(prefs, Keys.LAST_LOCAL_MUTATION, maxOf(timestampMillis, currentSynced + 1L))
        }
    }

    private fun itAssignMax(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        key: Preferences.Key<Long>,
        value: Long
    ) {
        val prev = prefs[key] ?: 0L
        prefs[key] = maxOf(prev, value)
    }

    suspend fun markSyncCompleted(
        cloudExportMillis: Long,
        status: String,
        syncWallTimeMillis: Long = System.currentTimeMillis()
    ) {
        appContext.ledgerDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNCED_CLOUD_EXPORT] = cloudExportMillis
            prefs[Keys.LAST_LOCAL_MUTATION] = cloudExportMillis
            prefs[Keys.LAST_BACKUP_TS] = syncWallTimeMillis
            prefs[Keys.LAST_BACKUP_STATUS] = status
        }
    }

    suspend fun updateBackupResult(timestampMillis: Long, status: String) {
        appContext.ledgerDataStore.edit {
            it[Keys.LAST_BACKUP_TS] = timestampMillis
            it[Keys.LAST_BACKUP_STATUS] = status
        }
    }
}
