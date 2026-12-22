package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.ThemeMode
import com.example.security.BiometricAvailability
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.viewmodel.LedgerUiState
import com.example.update.GitHubUpdateManager
import com.example.util.FinanceFormatters

@Composable
fun SettingsScreen(
    state: LedgerUiState,
    biometricAvailability: BiometricAvailability,
    onBack: () -> Unit,
    onEditUserName: () -> Unit,
    onOpenCategorySettings: () -> Unit,
    onOpenWalletSettings: () -> Unit,
    onOpenQuickLogSettings: () -> Unit,
    onOpenSavingsGoals: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenCurrencyPicker: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onBiometricToggle: (Boolean) -> Unit,
    onHideBalancesToggle: (Boolean) -> Unit,
    onConnectDrive: () -> Unit,
    onDisconnectDrive: () -> Unit,
    onAutoSyncToggle: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onRestoreFromDrive: () -> Unit,
    onExportLocalJson: () -> Unit,
    onImportLocalJson: () -> Unit,
    onSavePdf: () -> Unit,
    onSaveCsv: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onViewAvailableUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences
    val financeColors = LocalFinanceColors.current

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Top bar: Back circle + Settings
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, financeColors.cardBorder, CircleShape)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Profile & Account Sync Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onEditUserName)
                        .testTag("settings_profile_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = prefs.userName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = prefs.connectedDriveEmail ?: "Manage display name & local/Drive sync",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Edit profile",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Financial Setup Section (Matching BeHisabi Settings grouped card)
            item {
                Text(
                    text = "Financial Setup",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingsChevronRow(
                            icon = Icons.Rounded.Category,
                            title = "Category Settings",
                            subtitle = "Create and organize Expense, Income & Savings categories",
                            onClick = onOpenCategorySettings,
                            modifier = Modifier.testTag("settings_category_row")
                        )
                        HorizontalDivider(color = financeColors.cardBorder)
                        SettingsChevronRow(
                            icon = Icons.Rounded.PieChart,
                            title = "Category Budgets",
                            subtitle = "Set monthly spending limits & track progress",
                            onClick = onOpenBudgets,
                            modifier = Modifier.testTag("settings_budgets_row")
                        )
                        HorizontalDivider(color = financeColors.cardBorder)
                        SettingsChevronRow(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = "Wallet & Fee Settings",
                            subtitle = "Add wallets and manage default transfer fees",
                            onClick = onOpenWalletSettings,
                            modifier = Modifier.testTag("settings_wallets_row")
                        )
                        HorizontalDivider(color = financeColors.cardBorder)
                        val presetCount = state.quickLogPresets.size
                        SettingsChevronRow(
                            icon = Icons.Rounded.Bolt,
                            title = "Quick Log Items",
                            subtitle = if (presetCount == 0) {
                                "Add 1-tap expense & income presets with prices"
                            } else {
                                val label = if (presetCount == 1) "item" else "items"
                                "$presetCount saved $label • Set prices, edit or add items"
                            },
                            onClick = onOpenQuickLogSettings,
                            modifier = Modifier.testTag("settings_quick_log_row")
                        )
                        HorizontalDivider(color = financeColors.cardBorder)
                        val goalCount = state.savingsGoals.size
                        SettingsChevronRow(
                            icon = Icons.Rounded.Flag,
                            title = "Savings Goals",
                            subtitle = if (goalCount == 0) {
                                "Create targets, track progress & deposit or withdraw funds"
                            } else {
                                val goalLabel = if (goalCount == 1) "goal" else "goals"
                                "$goalCount active $goalLabel • Manage targets & transfers"
                            },
                            onClick = onOpenSavingsGoals,
                            modifier = Modifier.testTag("settings_goals_row")
                        )
                        HorizontalDivider(color = financeColors.cardBorder)
                        SettingsChevronRow(
                            icon = Icons.Rounded.CurrencyExchange,
                            title = "Currency Settings (${prefs.currencySymbol})",
                            subtitle = "Choose from 33+ currencies or set a custom currency",
                            onClick = onOpenCurrencyPicker,
                            modifier = Modifier.testTag("settings_currency_row")
                        )
                    }
                }
            }

            // Security & Preferences Section
            item {
                Text(
                    text = "Security, Theme & Cloud Sync",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Appearance Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Appearance", style = MaterialTheme.typography.titleMedium)
                        }
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = prefs.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                                    modifier = Modifier.testTag("theme_${mode.name.lowercase()}")
                                ) {
                                    Text(mode.label, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Biometric Security Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Biometric App Lock", style = MaterialTheme.typography.titleMedium)
                            val subtitle = when (biometricAvailability) {
                                BiometricAvailability.AVAILABLE -> "Require fingerprint, face, or device PIN on launch"
                                BiometricAvailability.NOT_ENROLLED -> "Enroll a fingerprint or screen lock in Android Settings first"
                                BiometricAvailability.UNAVAILABLE -> "Biometric authentication is unavailable on this device"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.biometricLockEnabled,
                            enabled = biometricAvailability == BiometricAvailability.AVAILABLE || prefs.biometricLockEnabled,
                            onCheckedChange = onBiometricToggle,
                            modifier = Modifier.testTag("biometric_toggle")
                        )
                    }
                }
            }

            // Hide Balances Privacy Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hide Balances", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Mask Home card and wallet balances until you tap the eye icon",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = prefs.hideBalances,
                            onCheckedChange = onHideBalancesToggle,
                            modifier = Modifier.testTag("hide_balances_toggle")
                        )
                    }
                }
            }

            // Google Drive Multi-Device Auto-Sync
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CloudSync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Google Drive Sync", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = prefs.connectedDriveEmail ?: "Not connected • Data stored locally only",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (state.isDriveBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            }
                        }

                        if (prefs.lastBackupTimestampMillis != null) {
                            val syncPrefix = if (prefs.hasPendingLocalChanges) "Pending local changes • Last sync: " else "Last sync: "
                            Text(
                                text = "$syncPrefix${FinanceFormatters.formatDateTime(prefs.lastBackupTimestampMillis)} (${prefs.lastBackupStatus ?: "OK"})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.pendingSyncConflict != null) financeColors.expense else MaterialTheme.colorScheme.primary
                            )
                        } else if (prefs.connectedDriveEmail != null && prefs.hasPendingLocalChanges) {
                            Text(
                                text = "Local changes waiting for next sync",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        AnimatedVisibility(visible = state.driveSetupError != null) {
                            val err = state.driveSetupError
                            if (err != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = financeColors.expense.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, financeColors.expense.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.WarningAmber,
                                                contentDescription = null,
                                                tint = financeColors.expense,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = err.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = financeColors.expense
                                            )
                                        }
                                        Text(
                                            text = err.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        if (prefs.connectedDriveEmail == null) {
                            Button(
                                onClick = onConnectDrive,
                                enabled = !state.isDriveBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("connect_drive_button")
                            ) {
                                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Connect Google Drive")
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto Backup & Sync",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Automatically backs up & syncs with Google Drive. Turn off to keep all records offline on this device",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = prefs.autoSyncEnabled,
                                    onCheckedChange = onAutoSyncToggle,
                                    modifier = Modifier.testTag("auto_sync_toggle")
                                )
                            }

                            HorizontalDivider(color = financeColors.cardBorder)

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = onSyncNow,
                                    enabled = !state.isDriveBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("drive_sync_now_button")
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sync Now")
                                }
                                FilledTonalButton(
                                    onClick = onRestoreFromDrive,
                                    enabled = !state.isDriveBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("drive_restore_button")
                                ) {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Restore")
                                }
                            }

                            OutlinedButton(
                                onClick = onDisconnectDrive,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Disconnect Google Drive")
                            }
                        }
                    }
                }
            }

            // Local JSON & Statement Exports
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text("Local Backups & Reports", style = MaterialTheme.typography.titleMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilledTonalButton(
                                onClick = onExportLocalJson,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_json_button")
                            ) {
                                Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save JSON")
                            }
                            OutlinedButton(
                                onClick = onImportLocalJson,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("import_json_button")
                            ) {
                                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import JSON")
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = onSavePdf,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save PDF")
                            }
                            OutlinedButton(
                                onClick = onSaveCsv,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save CSV")
                            }
                        }
                    }
                }
            }

            // App Updates (GitHub Releases)
            item {
                val updateState = state.appUpdate
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_app_updates_card")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("App Updates", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Installed v${BuildConfig.VERSION_NAME} • GitHub (${GitHubUpdateManager.GITHUB_OWNER}/${GitHubUpdateManager.GITHUB_REPO})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (updateState.isChecking || updateState.isDownloading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                        }

                        if (!updateState.statusMessage.isNullOrBlank()) {
                            val checkedSuffix = updateState.lastCheckedMillis?.let { ts ->
                                " • ${FinanceFormatters.formatDateTime(ts)}"
                            }.orEmpty()
                            Text(
                                text = "${updateState.statusMessage}$checkedSuffix",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (updateState.availableRelease != null) {
                                    financeColors.income
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onCheckForUpdates,
                                enabled = !updateState.isChecking && !updateState.isDownloading,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("check_updates_button")
                            ) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (updateState.isChecking) "Checking..." else "Check for Updates")
                            }

                            updateState.availableRelease?.let { available ->
                                FilledTonalButton(
                                    onClick = onViewAvailableUpdate,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("view_available_update_button")
                                ) {
                                    Text("View ${available.tagName}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsChevronRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
