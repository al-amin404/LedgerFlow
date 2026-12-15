package com.example.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.model.HistoryPeriodFilter
import com.example.data.model.TransactionType
import com.example.ui.components.AdvancedFiltersSheet
import com.example.ui.components.FinanceIcons
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoFigureSmall
import com.example.ui.viewmodel.LedgerUiState
import com.example.util.FinanceFormatters

@Composable
fun HistoryScreen(
    state: LedgerUiState,
    onSelectPeriod: (HistoryPeriodFilter) -> Unit,
    onApplyAdvancedFilters: (
        walletId: Long?,
        categories: Set<String>,
        minAmountCents: Long?,
        maxAmountCents: Long?,
        query: String
    ) -> Unit,
    onResetAdvancedFilters: () -> Unit,
    onSelectTxTypeFilter: (TransactionType?) -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    onExportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val currency = state.preferences.currencySymbol
    val walletMap = remember(state.allWallets) { state.allWallets.associateBy { it.id } }

    var periodMenuExpanded by remember { mutableStateOf(false) }
    var showAdvancedFilterSheet by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Top Controls Row: Period dropdown + Advanced Filters button + Export icon
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, financeColors.cardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { periodMenuExpanded = true }
                                .testTag("history_period_dropdown")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = state.historyPeriodFilter.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Select period",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = periodMenuExpanded,
                            onDismissRequest = { periodMenuExpanded = false }
                        ) {
                            HistoryPeriodFilter.entries.forEach { period ->
                                DropdownMenuItem(
                                    text = { Text(period.label) },
                                    onClick = {
                                        onSelectPeriod(period)
                                        periodMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { showAdvancedFilterSheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("history_filter_toggle")
                        ) {
                            Box {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Open Advanced Filters",
                                    tint = if (state.hasActiveAdvancedFilters) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onBackground
                                    }
                                )
                                if (state.hasActiveAdvancedFilters) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .align(Alignment.TopEnd)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onExportClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("history_export_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileDownload,
                                contentDescription = "Export financial reports",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Active Filter Banner (only when advanced filters are active)
            if (state.hasActiveAdvancedFilters) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            val parts = buildList {
                                state.selectedWalletFilterId?.let { wid ->
                                    add(walletMap[wid]?.name ?: "Wallet")
                                }
                                if (state.selectedCategoriesFilter.isNotEmpty()) {
                                    add("${state.selectedCategoriesFilter.size} categories")
                                }
                                if (state.minAmountFilterCents != null || state.maxAmountFilterCents != null) {
                                    add("Amount filtered")
                                }
                                if (state.searchQuery.isNotBlank()) {
                                    add("\"${state.searchQuery.trim()}\"")
                                }
                            }
                            Text(
                                text = "Filtered: ${parts.joinToString(" • ")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onResetAdvancedFilters) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear")
                            }
                        }
                    }
                }
            }

            // 3-Pill Type Filter Strip: All Types | Income | Expense
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp)
                    ) {
                        val segments = listOf(
                            null to "All Types",
                            TransactionType.INCOME to "Income",
                            TransactionType.EXPENSE to "Expense"
                        )
                        segments.forEach { (type, label) ->
                            val selected = state.txTypeFilter == type
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable { onSelectTxTypeFilter(type) }
                                    .testTag("history_type_${label.lowercase().replace(" ", "_")}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dark Summary Strip: Total Income | Total Spent
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = financeColors.heroCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Total Income",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = FinanceFormatters.formatCents(state.historyIncomeCents, currency),
                                style = MonoFigureSmall,
                                fontWeight = FontWeight.Bold,
                                color = financeColors.income,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        VerticalDivider(
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .height(34.dp)
                                .padding(horizontal = 12.dp)
                        )

                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Total Spent",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = FinanceFormatters.formatCents(state.historyExpenseCents, currency),
                                style = MonoFigureSmall,
                                fontWeight = FontWeight.Bold,
                                color = financeColors.expense,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Transaction Cards List
            if (state.historyTransactions.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp)
                        ) {
                            Text(
                                text = if (state.hasActiveAdvancedFilters) "No matching entries" else "No ledger entries yet",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (state.hasActiveAdvancedFilters) {
                                    "Try adjusting or resetting your active filters."
                                } else {
                                    "Tap + to record an expense, income, or wallet transfer."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.historyTransactions, key = { it.id }) { tx ->
                    LedgerHistoryEntryCard(
                        tx = tx,
                        walletMap = walletMap,
                        categories = state.categories,
                        currency = currency,
                        onClick = { onTransactionClick(tx) }
                    )
                }
            }
        }
    }

    if (showAdvancedFilterSheet) {
        AdvancedFiltersSheet(
            wallets = state.allWallets,
            categories = state.categories,
            currencySymbol = currency,
            initialWalletId = state.selectedWalletFilterId,
            initialCategories = state.selectedCategoriesFilter,
            initialMinCents = state.minAmountFilterCents,
            initialMaxCents = state.maxAmountFilterCents,
            initialQuery = state.searchQuery,
            maxAvailableCents = state.maxTransactionAmountCents,
            onDismiss = { showAdvancedFilterSheet = false },
            onReset = onResetAdvancedFilters,
            onApply = onApplyAdvancedFilters
        )
    }
}

@Composable
private fun LedgerHistoryEntryCard(
    tx: TransactionEntity,
    walletMap: Map<Long, WalletEntity>,
    categories: List<CategoryEntity>,
    currency: String,
    onClick: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val txType = TransactionType.fromRaw(tx.type)
    val wallet = walletMap[tx.walletId]
    val destWallet = tx.destinationWalletId?.let { walletMap[it] }
    val isTransfer = txType == TransactionType.TRANSFER

    val cardBg = if (isTransfer) financeColors.transferBg else MaterialTheme.colorScheme.surface
    val accent = when (txType) {
        TransactionType.INCOME -> financeColors.income
        TransactionType.EXPENSE -> financeColors.expense
        TransactionType.TRANSFER -> financeColors.transfer
    }
    val icon = if (isTransfer) {
        Icons.AutoMirrored.Rounded.CompareArrows
    } else {
        FinanceIcons.resolveCategoryIcon(tx.category, categories)
    }

    val walletBadgeColor = Color(wallet?.colorHex ?: 0xFF64748B)
    val titleText = when {
        isTransfer -> "Transfer"
        tx.note.isNotBlank() -> tx.note
        else -> tx.category
    }
    val badgeText = if (isTransfer) {
        "${wallet?.name ?: "Wallet"} → ${destWallet?.name ?: "Wallet"}"
    } else {
        wallet?.name ?: "Wallet"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (isTransfer) financeColors.transfer.copy(alpha = 0.25f) else financeColors.cardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("history_entry_${tx.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.3f), CircleShape)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = txType.label,
                    tint = accent,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isTransfer) financeColors.transfer else walletBadgeColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isTransfer) Color.White else walletBadgeColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = FinanceFormatters.formatShortHistoryDate(tx.timestampMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isTransfer && tx.note.isNotBlank()) {
                    Text(
                        text = tx.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                val amountLabel = when (txType) {
                    TransactionType.INCOME -> "+ ${FinanceFormatters.formatCents(tx.amountCents, currency)}"
                    TransactionType.EXPENSE -> "- ${FinanceFormatters.formatCents(tx.amountCents, currency)}"
                    TransactionType.TRANSFER -> "⇄ ${FinanceFormatters.formatCents(tx.amountCents, currency)}"
                }
                Text(
                    text = amountLabel,
                    style = MonoFigureSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                if (tx.feeCents > 0L) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "+ ${FinanceFormatters.formatCents(tx.feeCents, currency)} fee",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
