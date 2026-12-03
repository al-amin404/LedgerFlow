package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.LoanDueEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.model.LoanCategory
import com.example.data.model.LoanDirection
import com.example.data.model.LoanStatus
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoFigureLarge
import com.example.ui.theme.MonoFigureMedium
import com.example.ui.theme.MonoFigureSmall
import com.example.ui.viewmodel.LedgerUiState
import com.example.util.FinanceFormatters
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class LoanFilterTab(val label: String) {
    ALL("All"),
    LENT("Given"),
    BORROWED("Taken"),
    SHOP_DUE("Shop Due"),
    BANK("Bank/MFS")
}

@Composable
fun VaultScreen(
    state: LedgerUiState,
    onAddSavingsGoal: () -> Unit,
    onContributeGoal: (SavingsGoalEntity) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onAddLoanDue: () -> Unit,
    onRecordLoanPayment: (LoanDueEntity) -> Unit,
    onDeleteLoanDue: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Loans & Ledger, 1 = Savings Goals
    var loanSearch by remember { mutableStateOf("") }
    var loanFilter by remember { mutableStateOf(LoanFilterTab.ALL) }

    val currency = state.preferences.currencySymbol
    val financeColors = LocalFinanceColors.current
    val walletMap = remember(state.wallets) { state.wallets.associateBy { it.id } }
    val activeLoanCount = remember(state.loansDues) {
        state.loansDues.count { it.status != LoanStatus.SETTLED.name }
    }

    val filteredLoans = remember(state.loansDues, loanSearch, loanFilter) {
        val q = loanSearch.trim().lowercase()
        state.loansDues.filter { loan ->
            val matchesQuery = q.isEmpty() ||
                loan.counterparty.lowercase().contains(q) ||
                loan.note.lowercase().contains(q)
            val matchesTab = when (loanFilter) {
                LoanFilterTab.ALL -> true
                LoanFilterTab.LENT -> loan.direction == LoanDirection.LENT.name
                LoanFilterTab.BORROWED -> loan.direction == LoanDirection.BORROWED.name
                LoanFilterTab.SHOP_DUE -> loan.category == LoanCategory.SHOP_DUE.name
                LoanFilterTab.BANK -> loan.category == LoanCategory.BANK.name
            }
            matchesQuery && matchesTab
        }
    }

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
            // Header + coral + New Entry / + New Goal button
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (selectedSection == 0) "Loans & Ledger" else "Savings Goals",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = { if (selectedSection == 0) onAddLoanDue() else onAddSavingsGoal() },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag(if (selectedSection == 0) "add_loan_button" else "add_goal_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (selectedSection == 0) "New Entry" else "New Goal",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Toggle between Loans & Ledger and Savings Goals
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf("Loans & Dues", "Savings Goals").forEachIndexed { idx, label ->
                            val selected = selectedSection == idx
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (selected) financeColors.heroCard else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { selectedSection = idx }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedSection == 0) {
                // Net Loan Position Summary Card with nested Receivable + Payable cards
                item {
                    val netCents = state.totalReceivableCents - state.totalPayableCents
                    val isNetReceivable = netCents >= 0L
                    val netBadgeColor = if (isNetReceivable) financeColors.income else financeColors.expense

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Net Loan Position",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "$activeLoanCount Active",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = FinanceFormatters.formatCents(abs(netCents), currency),
                                    style = MonoFigureLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = netBadgeColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (isNetReceivable) "Receivable" else "Payable",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = netBadgeColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = financeColors.income.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, financeColors.income.copy(alpha = 0.28f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowUpward,
                                                contentDescription = null,
                                                tint = financeColors.income,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Receivable",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = financeColors.income
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = FinanceFormatters.formatCents(state.totalReceivableCents, currency),
                                            style = MonoFigureMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = financeColors.income
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = financeColors.expense.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, financeColors.expense.copy(alpha = 0.28f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDownward,
                                                contentDescription = null,
                                                tint = financeColors.expense,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Payable",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = financeColors.expense
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = FinanceFormatters.formatCents(state.totalPayableCents, currency),
                                            style = MonoFigureMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = financeColors.expense
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Search bar
                item {
                    OutlinedTextField(
                        value = loanSearch,
                        onValueChange = { loanSearch = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text("Search by name or shop...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("loans_search_input")
                    )
                }

                // Filter Tabs: All | Lent | Borrowed | Shop Due | Bank
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(4.dp)
                        ) {
                            LoanFilterTab.entries.forEach { tab ->
                                val selected = loanFilter == tab
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) financeColors.heroCard else Color.Transparent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { loanFilter = tab }
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredLoans.isEmpty()) {
                    item {
                        EmptyVaultCard(
                            icon = Icons.Rounded.Handshake,
                            title = if (state.loansDues.isEmpty()) "No loans or dues tracked" else "No matching records",
                            body = "Log money borrowed or lent, shop dues, or bank loans and track every repayment."
                        )
                    }
                } else {
                    items(filteredLoans, key = { it.id }) { loan ->
                        val walletName = loan.walletId?.let { walletMap[it]?.name }
                        LoanDueCard(
                            loan = loan,
                            linkedWalletName = if (loan.affectWallet) walletName else null,
                            currencySymbol = currency,
                            onRecordPayment = { onRecordLoanPayment(loan) },
                            onDelete = { onDeleteLoanDue(loan.id) }
                        )
                    }
                }
            } else {
                val totalSaved = state.savingsGoals.sumOf { it.savedCents }
                val totalTarget = state.savingsGoals.sumOf { it.targetCents }
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = financeColors.heroCard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                        ) {
                            Column {
                                Text(
                                    text = "Total Saved Across Goals",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = FinanceFormatters.formatCents(totalSaved, currency),
                                    style = MonoFigureMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = financeColors.income
                                )
                            }
                            Text(
                                text = "Target ${FinanceFormatters.formatCents(totalTarget, currency)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                if (state.savingsGoals.isEmpty()) {
                    item {
                        EmptyVaultCard(
                            icon = Icons.Rounded.Savings,
                            title = "No savings goals yet",
                            body = "Create targets for an emergency fund, travel, or major purchase and contribute from any wallet."
                        )
                    }
                } else {
                    items(state.savingsGoals, key = { it.id }) { goal ->
                        SavingsGoalCard(
                            goal = goal,
                            currencySymbol = currency,
                            onContribute = { onContributeGoal(goal) },
                            onDelete = { onDeleteGoal(goal.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavingsGoalCard(
    goal: SavingsGoalEntity,
    currencySymbol: String,
    onContribute: () -> Unit,
    onDelete: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val ratio = if (goal.targetCents > 0L) (goal.savedCents.toFloat() / goal.targetCents.toFloat()) else 0f
    val accent = Color(goal.colorHex)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(goal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${FinanceFormatters.formatCents(goal.savedCents, currencySymbol)} / ${FinanceFormatters.formatCents(goal.targetCents, currencySymbol)}",
                        style = MonoFigureSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(onClick = onContribute) { Text("Add") }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete savings goal",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { ratio.coerceIn(0f, 1f) },
                color = accent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(6.dp))
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${(ratio * 100f).roundToInt().coerceIn(0, 999)}% complete",
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
    }
}

@Composable
private fun LoanDueCard(
    loan: LoanDueEntity,
    linkedWalletName: String?,
    currencySymbol: String,
    onRecordPayment: () -> Unit,
    onDelete: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val dir = LoanDirection.fromRaw(loan.direction)
    val cat = LoanCategory.fromRaw(loan.category)
    val status = LoanStatus.fromRaw(loan.status)
    val remaining = (loan.principalCents - loan.settledCents).coerceAtLeast(0L)
    val ratio = if (loan.principalCents > 0L) loan.settledCents.toFloat() / loan.principalCents.toFloat() else 0f
    val accent = if (dir == LoanDirection.LENT) financeColors.income else financeColors.expense

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = if (dir == LoanDirection.LENT) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                        contentDescription = dir.label,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = loan.counterparty,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val subtitle = buildString {
                        append("${dir.label} • ${cat.label}")
                        if (linkedWalletName != null) {
                            append(" • $linkedWalletName")
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = FinanceFormatters.formatCents(loan.principalCents, currencySymbol),
                        style = MonoFigureSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = FinanceFormatters.formatShortDate(loan.createdAtMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (loan.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = loan.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { ratio.coerceIn(0f, 1f) },
                color = accent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Paid: ${FinanceFormatters.formatCents(loan.settledCents, currencySymbol)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = financeColors.income
                )
                Text(
                    text = "Remaining: ${FinanceFormatters.formatCents(remaining, currencySymbol)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (status != LoanStatus.SETTLED) {
                    FilledTonalButton(onClick = onRecordPayment) {
                        Text(if (dir == LoanDirection.LENT) "Record Receipt" else "Record Payment")
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = financeColors.income.copy(alpha = 0.14f),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Text(
                            text = "Settled",
                            style = MaterialTheme.typography.labelSmall,
                            color = financeColors.income,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete loan record",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyVaultCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String
) {
    val financeColors = LocalFinanceColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
