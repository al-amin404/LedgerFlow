package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.LoanDueEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.model.LoanCategory
import com.example.data.model.LoanDirection
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoFigureLarge
import com.example.ui.theme.MonoFigureSmall
import com.example.ui.viewmodel.BudgetProgress
import com.example.util.FinanceFormatters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanPaymentWorkflowSheet(
    loan: LoanDueEntity,
    wallets: List<WalletEntity>,
    currencySymbol: String,
    hideBalances: Boolean = false,
    onDismiss: () -> Unit,
    onRecordPayment: (paymentCents: Long, walletId: Long?, timestampMillis: Long) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isLent = LoanDirection.fromRaw(loan.direction) == LoanDirection.LENT
    val accent = if (isLent) financeColors.income else financeColors.expense
    val remaining = (loan.principalCents - loan.settledCents).coerceAtLeast(0L)
    val progressRatio = if (loan.principalCents > 0L) {
        (loan.settledCents.toFloat() / loan.principalCents.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    var selectedWalletId by remember(wallets) { mutableStateOf<Long?>(wallets.firstOrNull()?.id) }
    var amountExpr by remember(loan.id) {
        mutableStateOf(if (remaining > 0L) formatSheetEditableCents(remaining) else "")
    }
    var timestampMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isCustomDateSelected by remember { mutableStateOf(false) }
    var showDateTimeDialog by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val evaluatedCents = remember(amountExpr) {
        FinanceFormatters.evaluateAmountExpression(amountExpr)
    }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
                .testTag("loan_payment_sheet")
        ) {
            // Header Row: Title + Date/Time Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isLent) "Record Receipt" else "Record Payment",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isCustomDateSelected) MaterialTheme.colorScheme.primaryContainer else financeColors.cardElevated,
                    border = BorderStroke(
                        1.dp,
                        if (isCustomDateSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else financeColors.cardBorder
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showDateTimeDialog = true }
                        .testTag("loan_payment_datetime_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = if (isCustomDateSelected) Icons.Rounded.CalendarToday else Icons.Rounded.Schedule,
                            contentDescription = "Select date and time",
                            tint = if (isCustomDateSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCustomDateSelected) FinanceFormatters.formatChipDateTime(timestampMillis) else "Now",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isCustomDateSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Counterparty & Settlement Progress Summary Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = accent.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = loan.counterparty,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${if (isLent) "Receiving" else "Paying"} • ${LoanCategory.fromRaw(loan.category).label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = FinanceFormatters.formatCents(remaining, currencySymbol),
                                style = MonoFigureSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progressRatio },
                        color = accent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isLent) {
                                "Collected ${FinanceFormatters.formatCents(loan.settledCents, currencySymbol)} of ${FinanceFormatters.formatCents(loan.principalCents, currencySymbol)}"
                            } else {
                                "Paid ${FinanceFormatters.formatCents(loan.settledCents, currencySymbol)} of ${FinanceFormatters.formatCents(loan.principalCents, currencySymbol)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Remaining",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Wallet Selector
            Text(
                text = if (isLent) "Deposit into Wallet" else "Pay from Wallet",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                wallets.forEach { wallet ->
                    val selected = selectedWalletId == wallet.id
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else financeColors.cardElevated,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else financeColors.cardBorder
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedWalletId = wallet.id }
                            .testTag("loan_payment_wallet_${wallet.id}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = wallet.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = FinanceFormatters.formatBalanceCents(
                                    cents = wallet.balanceCents,
                                    currencySymbol = currencySymbol,
                                    hideBalance = hideBalances
                                ),
                                style = MonoFigureSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                val recordOnlySelected = selectedWalletId == null
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (recordOnlySelected) MaterialTheme.colorScheme.primaryContainer else financeColors.cardElevated,
                    border = BorderStroke(
                        width = if (recordOnlySelected) 1.5.dp else 1.dp,
                        color = if (recordOnlySelected) MaterialTheme.colorScheme.primary else financeColors.cardBorder
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selectedWalletId = null }
                        .testTag("loan_payment_record_only")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "Record Only",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (recordOnlySelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "No wallet impact",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Amount Readout Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = financeColors.cardElevated,
                border = BorderStroke(1.dp, financeColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Amount",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (amountExpr.isEmpty()) "$currencySymbol 0" else "$currencySymbol $amountExpr",
                            style = MonoFigureLarge.copy(fontSize = 26.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("loan_payment_amount_display")
                        )
                    }
                    if (amountExpr.any { it == '+' || it == '-' || it == '×' || it == '÷' } && evaluatedCents != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "= ${FinanceFormatters.formatCents(evaluatedCents, currencySymbol)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick add / Full Remaining chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                listOf(500_00L, 1000_00L, 2000_00L, 5000_00L).forEach { addCents ->
                    val labelWhole = (addCents / 100L).toString()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = financeColors.cardElevated,
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val nextCents = (evaluatedCents ?: 0L) + addCents
                                val clamped = if (remaining > 0L) nextCents.coerceAtMost(remaining) else nextCents
                                amountExpr = formatSheetEditableCents(clamped)
                                errorText = null
                            }
                            .testTag("loan_quick_add_$labelWhole")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = "+$currencySymbol$labelWhole",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (remaining > 0L) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accent),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                amountExpr = formatSheetEditableCents(remaining)
                                errorText = null
                            }
                            .testTag("loan_payment_full_chip")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = "Full Remaining",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            CalculatorKeypad(
                onKeyPress = { key ->
                    errorText = null
                    amountExpr = applySheetCalculatorKey(amountExpr, key)
                }
            )

            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("loan_payment_cancel_button")
                ) {
                    Text(
                        text = "Cancel",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = {
                        val cents = evaluatedCents ?: 0L
                        when {
                            cents <= 0L -> errorText = "Enter an amount greater than zero."
                            remaining > 0L && cents > remaining ->
                                errorText = "Amount cannot exceed remaining ${FinanceFormatters.formatCents(remaining, currencySymbol)}."
                            else -> onRecordPayment(cents, selectedWalletId, timestampMillis)
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("loan_payment_confirm_button")
                ) {
                    Text(
                        text = if (isLent) "Confirm Receipt" else "Confirm Payment",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showDateTimeDialog) {
        CustomDateTimeDialog(
            initialMillis = timestampMillis,
            onDismiss = { showDateTimeDialog = false },
            onConfirm = { newMillis ->
                timestampMillis = newMillis
                isCustomDateSelected = true
                showDateTimeDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetEditorWorkflowSheet(
    monthLabel: String,
    expenseCategories: List<CategoryEntity>,
    existingBudgets: List<BudgetProgress>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (category: String, limitCents: Long) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val categoryNames = remember(expenseCategories) {
        expenseCategories.map { it.name }.ifEmpty {
            listOf("Food", "Transport", "Bills & Utilities", "Shopping", "Health")
        }
    }
    val existingByCategory = remember(existingBudgets) {
        existingBudgets.associateBy { it.budget.category }
    }

    var selectedCategory by remember(categoryNames) { mutableStateOf(categoryNames.first()) }
    var limitExpr by remember(categoryNames, existingByCategory) {
        val initial = existingByCategory[categoryNames.first()]?.budget?.limitCents
        mutableStateOf(if (initial != null && initial > 0L) formatSheetEditableCents(initial) else "")
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val activeExisting = existingByCategory[selectedCategory]
    val evaluatedCents = remember(limitExpr) {
        FinanceFormatters.evaluateAmountExpression(limitExpr)
    }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
                .testTag("budget_editor_sheet")
        ) {
            // Header Row: Title + Month Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Set Monthly Budget",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                categoryNames.forEach { catName ->
                    val selected = selectedCategory == catName
                    val existing = existingByCategory[catName]
                    val icon = FinanceIcons.resolveCategoryIcon(catName, expenseCategories)
                    val matchedCategory = expenseCategories.firstOrNull { it.name.equals(catName, ignoreCase = true) }
                    val accent = if (matchedCategory != null) {
                        Color(matchedCategory.colorHex)
                    } else {
                        MaterialTheme.colorScheme.primary
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            financeColors.cardElevated
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else financeColors.cardBorder
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                selectedCategory = catName
                                errorText = null
                                val prevLimit = existingByCategory[catName]?.budget?.limitCents
                                limitExpr = if (prevLimit != null && prevLimit > 0L) {
                                    formatSheetEditableCents(prevLimit)
                                } else {
                                    ""
                                }
                            }
                            .testTag("budget_category_${catName.lowercase().replace(" ", "_")}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .heightIn(min = 64.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = if (selected) 0.22f else 0.14f))
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = catName,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = catName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            if (existing != null) {
                                Text(
                                    text = FinanceFormatters.formatCompactCents(existing.budget.limitCents, currencySymbol),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Limit Amount Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = financeColors.cardElevated,
                border = BorderStroke(1.dp, financeColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Monthly Limit",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (limitExpr.isEmpty()) "$currencySymbol 0" else "$currencySymbol $limitExpr",
                            style = MonoFigureLarge.copy(fontSize = 26.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("budget_amount_display")
                        )
                    }
                    if (limitExpr.any { it == '+' || it == '-' || it == '×' || it == '÷' } && evaluatedCents != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "= ${FinanceFormatters.formatCents(evaluatedCents, currencySymbol)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (activeExisting != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Current: ${FinanceFormatters.formatCents(activeExisting.budget.limitCents, currencySymbol)} • Spent: ${FinanceFormatters.formatCents(activeExisting.spentCents, currencySymbol)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Preset Chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                listOf(1_000_00L, 2_000_00L, 5_000_00L, 10_000_00L, 20_000_00L).forEach { presetCents ->
                    val labelWhole = presetCents / 100L
                    val shortLabel = "${labelWhole / 1000L}K"
                    val isPresetSelected = evaluatedCents == presetCents
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isPresetSelected) MaterialTheme.colorScheme.primaryContainer else financeColors.cardElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isPresetSelected) MaterialTheme.colorScheme.primary else financeColors.cardBorder
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                limitExpr = labelWhole.toString()
                                errorText = null
                            }
                            .testTag("budget_preset_$shortLabel")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = "$currencySymbol$shortLabel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isPresetSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            CalculatorKeypad(
                onKeyPress = { key ->
                    errorText = null
                    limitExpr = applySheetCalculatorKey(limitExpr, key)
                }
            )

            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("budget_cancel_button")
                ) {
                    Text(
                        text = "Cancel",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = {
                        val cents = evaluatedCents ?: 0L
                        if (cents <= 0L) {
                            errorText = "Enter a budget limit greater than zero."
                        } else {
                            onSave(selectedCategory, cents)
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("save_budget_button")
                ) {
                    Text(
                        text = if (activeExisting != null) "Update Budget" else "Save Budget",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun applySheetCalculatorKey(expr: String, key: String): String {
    return when (key) {
        "BACK" -> if (expr.isNotEmpty()) expr.dropLast(1) else expr
        ".", "+", "-", "×", "÷" -> {
            if (expr.isNotEmpty()) {
                val last = expr.last()
                val ops = setOf('+', '-', '×', '÷', '.')
                if (last in ops) {
                    expr.dropLast(1) + key
                } else if (
                    key != "." ||
                    !expr.substringAfterLast('+')
                        .substringAfterLast('-')
                        .substringAfterLast('×')
                        .substringAfterLast('÷')
                        .contains('.')
                ) {
                    expr + key
                } else {
                    expr
                }
            } else if (key == ".") {
                "0."
            } else {
                expr
            }
        }
        else -> {
            if (expr == "0") key
            else if (expr.length < 18) expr + key
            else expr
        }
    }
}

private fun formatSheetEditableCents(cents: Long): String {
    val whole = cents / 100L
    val rem = cents % 100L
    return if (rem == 0L) whole.toString() else String.format(Locale.US, "%.2f", cents / 100.0)
}
