package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.CashflowBarChart
import com.example.ui.components.DailyCumulativeLineChart
import com.example.ui.components.SpendingDonutChart
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoFigureSmall
import com.example.ui.viewmodel.BudgetProgress
import com.example.ui.viewmodel.LedgerUiState
import com.example.util.FinanceFormatters
import kotlin.math.roundToInt

@Composable
fun InsightsScreen(
    state: LedgerUiState,
    onShiftMonth: (Int) -> Unit,
    onAddBudgetClick: () -> Unit,
    onDeleteBudgetClick: (Long) -> Unit,
    onShareCsv: () -> Unit,
    onSaveCsv: () -> Unit,
    onSharePdf: () -> Unit,
    onSavePdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = state.preferences.currencySymbol
    val financeColors = LocalFinanceColors.current
    var pendingDeleteBudget by remember { mutableStateOf<BudgetProgress?>(null) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("Spending Insights", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Net: ${FinanceFormatters.formatCents(state.monthlyNetCents, currency, showPlus = true)}",
                            style = MonoFigureSmall,
                            color = if (state.monthlyNetCents >= 0) financeColors.income else financeColors.expense
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onShiftMonth(-1) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                            }
                            Text(
                                text = FinanceFormatters.formatMonthLabel(state.selectedMonthKey),
                                style = MaterialTheme.typography.labelLarge
                            )
                            IconButton(
                                onClick = { onShiftMonth(1) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                            }
                        }
                    }
                }
            }

            // Donut Chart Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Category Breakdown", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Tap any category row to focus",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        SpendingDonutChart(
                            items = state.categoryBreakdown,
                            totalExpenseCents = state.monthlyExpenseCents,
                            currencySymbol = currency
                        )
                    }
                }
            }

            // 6-Month Cashflow Bar Chart
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("6-Month Income vs. Expenses", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        CashflowBarChart(
                            months = state.sixMonthCashflow,
                            currencySymbol = currency
                        )
                    }
                }
            }

            // Daily Cumulative Curve
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Daily Spending Velocity", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        DailyCumulativeLineChart(
                            points = state.dailyCumulativeSpend,
                            totalBudgetLimitCents = state.totalBudgetLimitCents,
                            currencySymbol = currency
                        )
                    }
                }
            }

            // Monthly Category Budgets
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Monthly Budgets", style = MaterialTheme.typography.titleLarge)
                    FilledTonalButton(
                        onClick = onAddBudgetClick,
                        modifier = Modifier.testTag("set_budget_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Set Budget")
                    }
                }
            }

            if (state.budgets.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No monthly budgets set for ${FinanceFormatters.formatMonthLabel(state.selectedMonthKey)}. Tap 'Set Budget' to track category limits.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(state.budgets, key = { it.budget.id }) { item ->
                    BudgetProgressCard(
                        progress = item,
                        currencySymbol = currency,
                        onDelete = { pendingDeleteBudget = item }
                    )
                }
            }

            // Financial Report Exports
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Text("Export Financial Reports", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Generate formatted statements for ${FinanceFormatters.formatMonthLabel(state.selectedMonthKey)}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onSharePdf,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_share_pdf")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share PDF")
                            }
                            OutlinedButton(
                                onClick = onSavePdf,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_save_pdf")
                            ) {
                                Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save PDF")
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilledTonalButton(
                                onClick = onShareCsv,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_share_csv")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share CSV")
                            }
                            OutlinedButton(
                                onClick = onSaveCsv,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_save_csv")
                            ) {
                                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save CSV")
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteBudget?.let { item ->
        val limitFormatted = FinanceFormatters.formatCents(item.budget.limitCents, currency)
        AlertDialog(
            onDismissRequest = { pendingDeleteBudget = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Delete Budget?") },
            text = {
                Text(
                    text = "Remove the $limitFormatted monthly budget for '${item.budget.category}'?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBudgetClick(item.budget.id)
                        pendingDeleteBudget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_budget_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBudget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun BudgetProgressCard(
    progress: BudgetProgress,
    currencySymbol: String,
    onDelete: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val statusColor = when {
        progress.ratio >= 0.95f -> financeColors.expense
        progress.ratio >= 0.75f -> financeColors.warning
        else -> financeColors.income
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(progress.budget.category, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${FinanceFormatters.formatCents(progress.spentCents, currencySymbol)} of ${FinanceFormatters.formatCents(progress.budget.limitCents, currencySymbol)}",
                        style = MonoFigureSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${(progress.ratio * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = statusColor
                    )
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete budget",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress.ratio.coerceIn(0f, 1f) },
                color = statusColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(6.dp))
            )
        }
    }
}
