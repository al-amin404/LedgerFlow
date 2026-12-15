package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.QuickLogPresetEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.model.TransactionType
import com.example.data.model.WalletType
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoFigureSmall
import com.example.util.FinanceFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionsSheet(
    canTransfer: Boolean,
    onDismiss: () -> Unit,
    onSelectIncome: () -> Unit,
    onSelectExpense: () -> Unit,
    onSelectTransfer: () -> Unit,
    onSelectQuickLog: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Quick Actions",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Choose how you want to record your transaction",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickActionTileCard(
                    title = "Income",
                    subtitle = "Record money received",
                    icon = Icons.Rounded.ArrowDownward,
                    accent = financeColors.income,
                    onClick = onSelectIncome,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_income")
                )
                QuickActionTileCard(
                    title = "Expense",
                    subtitle = "Record spending or bill",
                    icon = Icons.Rounded.ArrowUpward,
                    accent = financeColors.expense,
                    onClick = onSelectExpense,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_expense")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickActionTileCard(
                    title = "Transfer",
                    subtitle = if (canTransfer) "Move between wallets" else "Needs 2+ wallets",
                    icon = Icons.AutoMirrored.Rounded.CompareArrows,
                    accent = financeColors.transfer,
                    enabled = true,
                    onClick = onSelectTransfer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_transfer")
                )
                QuickActionTileCard(
                    title = "Quick Log",
                    subtitle = "Fast preset entry",
                    icon = Icons.Rounded.Bolt,
                    accent = financeColors.warning,
                    onClick = onSelectQuickLog,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_quick_log")
                )
            }
        }
    }
}

@Composable
private fun QuickActionTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

data class QuickLogPreset(
    val title: String,
    val category: String,
    val type: TransactionType,
    val amountCents: Long,
    val note: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickLogPresetsSheet(
    wallets: List<WalletEntity>,
    savedPresets: List<QuickLogPresetEntity>,
    categories: List<CategoryEntity>,
    recentTransactions: List<TransactionEntity>,
    showRecentEntries: Boolean,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onManagePresets: () -> Unit,
    onLogPreset: (walletId: Long, preset: QuickLogPreset) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedWalletId by remember(wallets) { mutableLongStateOf(wallets.firstOrNull()?.id ?: 0L) }

    val configuredPresets = remember(savedPresets) {
        savedPresets.map { entity ->
            QuickLogPreset(
                title = entity.title,
                category = entity.category,
                type = TransactionType.fromRaw(entity.type),
                amountCents = entity.amountCents,
                note = entity.note.ifBlank { entity.title }
            )
        }
    }

    val recentPresets = remember(recentTransactions, configuredPresets, showRecentEntries) {
        if (!showRecentEntries) {
            emptyList()
        } else {
            val existingKeys = configuredPresets
                .map { "${it.title.lowercase()}_${it.category.lowercase()}_${it.amountCents}" }
                .toSet()
            recentTransactions
                .filter { it.type != TransactionType.TRANSFER.name && it.amountCents > 0L }
                .distinctBy { "${it.category}_${it.amountCents}_${it.note}" }
                .map { tx ->
                    QuickLogPreset(
                        title = tx.note.ifBlank { tx.category },
                        category = tx.category,
                        type = TransactionType.fromRaw(tx.type),
                        amountCents = tx.amountCents,
                        note = tx.note
                    )
                }
                .filterNot { "${it.title.lowercase()}_${it.category.lowercase()}_${it.amountCents}" in existingKeys }
                .take(3)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(financeColors.warning.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = financeColors.warning
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Quick Log",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "1-tap logging with your preset prices",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onManagePresets)
                        .testTag("quick_log_manage_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Manage Quick Log items",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Manage",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (wallets.isNotEmpty()) {
                Text(
                    text = "WALLET",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    wallets.forEach { wallet ->
                        val selected = selectedWalletId == wallet.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else financeColors.cardElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else financeColors.cardBorder
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedWalletId = wallet.id }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = FinanceIcons.walletIcon(WalletType.fromRaw(wallet.type)),
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else Color(wallet.colorHex),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = wallet.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "SAVED ITEMS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (configuredPresets.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = financeColors.cardElevated,
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp)
                    ) {
                        Text(
                            text = "No saved Quick Log items",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Add your frequent items and prices in Settings to log them in one tap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = onManagePresets,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("quick_log_empty_manage_button")
                        ) {
                            Text("Set Up Quick Log Items")
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    configuredPresets.forEach { preset ->
                        QuickLogPresetTile(
                            preset = preset,
                            categories = categories,
                            currencySymbol = currencySymbol,
                            enabled = selectedWalletId != 0L,
                            onClick = { onLogPreset(selectedWalletId, preset) }
                        )
                    }
                }
            }

            if (recentPresets.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "RECENT ENTRIES",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentPresets.forEach { preset ->
                        QuickLogPresetTile(
                            preset = preset,
                            categories = categories,
                            currencySymbol = currencySymbol,
                            enabled = selectedWalletId != 0L,
                            onClick = { onLogPreset(selectedWalletId, preset) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickLogPresetTile(
    preset: QuickLogPreset,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val typeAccent = if (preset.type == TransactionType.INCOME) financeColors.income else financeColors.expense
    val matchedCat = remember(preset.category, categories) {
        categories.firstOrNull { it.name.equals(preset.category, ignoreCase = true) }
    }
    val iconAccent = matchedCat?.let { Color(it.colorHex) } ?: typeAccent

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = financeColors.cardElevated,
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconAccent.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = FinanceIcons.resolveCategoryIcon(preset.category, categories),
                    contentDescription = preset.category,
                    tint = iconAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${preset.type.label} • ${preset.category}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = FinanceFormatters.formatCents(preset.amountCents, currencySymbol),
                style = MonoFigureSmall,
                fontWeight = FontWeight.Bold,
                color = typeAccent
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Log preset",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

