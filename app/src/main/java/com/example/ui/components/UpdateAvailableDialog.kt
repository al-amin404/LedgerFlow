package com.example.ui.components

import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoFigureSmall
import com.example.ui.viewmodel.AppUpdateState
import com.example.update.GitHubReleaseUpdate

@Composable
fun UpdateAvailableDialog(
    updateState: AppUpdateState,
    release: GitHubReleaseUpdate,
    onDownloadAndInstall: () -> Unit,
    onOpenGitHub: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val financeColors = LocalFinanceColors.current
    val sizeText = if (release.apkSizeBytes > 0L) {
        Formatter.formatShortFileSize(context, release.apkSizeBytes)
    } else {
        "APK"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Update Available",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = financeColors.income.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} → ${release.tagName} • $sizeText",
                        style = MonoFigureSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = financeColors.income,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = release.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = financeColors.cardElevated,
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp, max = 180.dp)
                ) {
                    Text(
                        text = release.releaseNotes.trim(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }

                AnimatedVisibility(visible = updateState.isDownloading) {
                    val progress = if (updateState.totalBytes > 0L) {
                        (updateState.downloadedBytes.toFloat() / updateState.totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else {
                        null
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = updateState.stageLabel ?: "Downloading update...",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = "${Formatter.formatShortFileSize(context, updateState.downloadedBytes)} / ${Formatter.formatShortFileSize(context, updateState.totalBytes)}",
                                style = MonoFigureSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = updateState.verifiedSha256 != null && !updateState.isDownloading) {
                    val shaPreview = updateState.verifiedSha256.orEmpty().take(16)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = financeColors.income.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, financeColors.income.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = financeColors.income,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "SHA-256 verified ($shaPreview…)",
                                style = MaterialTheme.typography.labelMedium,
                                color = financeColors.income
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = updateState.needsUnknownSourcesPermission) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Allow 'Install unknown apps' for HisabBee in Android Settings to finish installing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = updateState.downloadError != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = financeColors.expense.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, financeColors.expense.copy(alpha = 0.32f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = financeColors.expense,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = updateState.downloadError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = financeColors.expense
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.Start,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        onClick = onOpenGitHub,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("update_open_github_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open on GitHub")
                    }
                }
            }
        },
        confirmButton = {
            val primaryLabel = when {
                updateState.isDownloading -> "Downloading..."
                updateState.needsUnknownSourcesPermission -> "Allow Installs"
                updateState.verifiedApkUri != null -> "Install Update"
                else -> "Download & Install"
            }
            val primaryIcon = if (updateState.verifiedApkUri != null) {
                Icons.Rounded.InstallMobile
            } else {
                Icons.Rounded.Download
            }
            Button(
                onClick = onDownloadAndInstall,
                enabled = !updateState.isDownloading,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("update_install_button")
            ) {
                Icon(primaryIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(primaryLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("update_dismiss_button")
            ) {
                Text(if (updateState.isDownloading) "Cancel" else "Later")
            }
        }
    )
}
