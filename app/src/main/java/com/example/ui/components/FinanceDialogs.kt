package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.LoanDueEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.model.LedgerFlowBackupSnapshot
import com.example.data.model.LoanDirection
import com.example.data.model.SupportedCurrencies
import com.example.data.model.TransactionType
import com.example.ui.theme.WalletSwatches
import com.example.ui.viewmodel.SyncConflictState
import com.example.util.FinanceFormatters
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddTransactionDialog(
    wallets: List<WalletEntity>,
    expenseCategories: List<CategoryEntity>,
    incomeCategories: List<CategoryEntity>,
    initialType: TransactionType = TransactionType.EXPENSE,
    initialTransaction: TransactionEntity? = null,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (
        walletId: Long,
        destinationWalletId: Long?,
        type: TransactionType,
        category: String,
        amountCents: Long,
        feeCents: Long,
        note: String
    ) -> Unit
) {
    val startType = initialTransaction?.let { TransactionType.fromRaw(it.type) } ?: initialType
    var txType by remember { mutableStateOf(startType) }
    var selectedWalletId by remember {
        mutableLongStateOf(initialTransaction?.walletId ?: wallets.firstOrNull()?.id ?: 0L)
    }
    var destinationWalletId by remember {
        mutableLongStateOf(
            initialTransaction?.destinationWalletId
                ?: wallets.getOrNull(1)?.id
                ?: wallets.firstOrNull()?.id
                ?: 0L
        )
    }

    val expenseNames = remember(expenseCategories) {
        expenseCategories.map { it.name }.ifEmpty { listOf("Food", "Transport", "Bills & Utilities", "Shopping", "Other Expense") }
    }
    val incomeNames = remember(incomeCategories) {
        incomeCategories.map { it.name }.ifEmpty { listOf("Salary", "Business", "Freelance", "Other Income") }
    }

    var category by remember {
        mutableStateOf(
            initialTransaction?.category ?: if (startType == TransactionType.INCOME) incomeNames.first() else expenseNames.first()
        )
    }
    var amountText by remember {
        mutableStateOf(
            initialTransaction?.let { String.format(Locale.US, "%.2f", it.amountCents / 100.0) } ?: ""
        )
    }
    var feeText by remember {
        mutableStateOf(
            if (initialTransaction != null && initialTransaction.feeCents > 0L) {
                String.format(Locale.US, "%.2f", initialTransaction.feeCents / 100.0)
            } else ""
        )
    }
    var feeManuallyEdited by remember { mutableStateOf(initialTransaction != null) }
    var note by remember { mutableStateOf(initialTransaction?.note ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val sourceWallet = wallets.firstOrNull { it.id == selectedWalletId }
    LaunchedEffect(txType, selectedWalletId, amountText) {
        if (txType == TransactionType.TRANSFER && !feeManuallyEdited) {
            val amtCents = FinanceFormatters.parseAmountToCents(amountText) ?: 0L
            val autoFeeCents = FinanceFormatters.computeTransferFeeCents(sourceWallet, amtCents)
            feeText = if (autoFeeCents > 0L) String.format(Locale.US, "%.2f", autoFeeCents / 100.0) else ""
        } else if (txType != TransactionType.TRANSFER && !feeManuallyEdited) {
            feeText = ""
        }
    }

    val categories = if (txType == TransactionType.INCOME) incomeNames else expenseNames

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialTransaction == null) "Record Transaction" else "Edit Transaction") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TransactionType.entries.forEachIndexed { idx, type ->
                        val enabled = type != TransactionType.TRANSFER || wallets.size >= 2
                        SegmentedButton(
                            selected = txType == type,
                            enabled = enabled,
                            onClick = {
                                txType = type
                                if (type == TransactionType.INCOME && !incomeNames.contains(category)) {
                                    category = incomeNames.first()
                                } else if (type == TransactionType.EXPENSE && !expenseNames.contains(category)) {
                                    category = expenseNames.first()
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = TransactionType.entries.size
                            )
                        ) {
                            Text(type.label, maxLines = 1)
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorText = null },
                    label = { Text("Amount ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_amount_input")
                )

                Text(
                    text = if (txType == TransactionType.TRANSFER) "From Wallet" else "Wallet",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    wallets.forEach { w ->
                        FilterChip(
                            selected = selectedWalletId == w.id,
                            onClick = { selectedWalletId = w.id },
                            label = { Text(w.name) }
                        )
                    }
                }

                if (txType == TransactionType.TRANSFER) {
                    Text("To Wallet", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        wallets.forEach { w ->
                            FilterChip(
                                selected = destinationWalletId == w.id,
                                onClick = { destinationWalletId = w.id },
                                label = { Text(w.name) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it; feeManuallyEdited = true },
                        label = { Text("Transfer Fee ($currencySymbol) • Auto from wallet") },
                        placeholder = { Text("0.00") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tx_fee_input")
                    )
                } else {
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note / Merchant (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = FinanceFormatters.parseAmountToCents(amountText)
                    val parsedFee = if (feeText.isBlank()) 0L else FinanceFormatters.parseAmountToCents(feeText) ?: 0L
                    when {
                        wallets.isEmpty() -> errorText = "Create a wallet first."
                        cents == null || cents <= 0L -> errorText = "Enter an amount greater than zero."
                        txType == TransactionType.TRANSFER && selectedWalletId == destinationWalletId ->
                            errorText = "Select two different wallets for a transfer."
                        else -> onSave(
                            selectedWalletId,
                            if (txType == TransactionType.TRANSFER) destinationWalletId else null,
                            txType,
                            category,
                            cents,
                            parsedFee,
                            note
                        )
                    }
                },
                modifier = Modifier.testTag("save_tx_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetEditorDialog(
    monthLabel: String,
    expenseCategories: List<CategoryEntity>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (category: String, limitCents: Long) -> Unit
) {
    val categoryNames = remember(expenseCategories) {
        expenseCategories.map { it.name }.ifEmpty { listOf("Food", "Transport", "Bills & Utilities", "Shopping", "Health") }
    }
    var selectedCategory by remember { mutableStateOf(categoryNames.first()) }
    var limitText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Monthly Budget ($monthLabel)") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categoryNames.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it; errorText = null },
                    label = { Text("Monthly Limit ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = FinanceFormatters.parseAmountToCents(limitText)
                    if (cents == null || cents <= 0L) errorText = "Enter a valid budget limit."
                    else onSave(selectedCategory, cents)
                },
                modifier = Modifier.testTag("save_budget_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SavingsGoalEditorDialog(
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (name: String, targetCents: Long, initialSavedCents: Long, colorHex: Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var initialText by remember { mutableStateOf("0.00") }
    var selectedColor by remember { mutableLongStateOf(WalletSwatches.first()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Savings Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("Goal Name") },
                    placeholder = { Text("e.g., Emergency Fund, Laptop") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it; errorText = null },
                    label = { Text("Target Amount ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = initialText,
                    onValueChange = { initialText = it; errorText = null },
                    label = { Text("Already Saved ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WalletSwatches.take(6).forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .then(
                                    if (selectedColor == swatch) Modifier.border(
                                        2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape
                                    ) else Modifier
                                )
                                .clickable { selectedColor = swatch }
                        )
                    }
                }
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = FinanceFormatters.parseAmountToCents(targetText)
                    val initial = FinanceFormatters.parseAmountToCents(initialText) ?: 0L
                    when {
                        name.isBlank() -> errorText = "Enter a goal name."
                        target == null || target <= 0L -> errorText = "Enter a target amount."
                        else -> onSave(name.trim(), target, initial, selectedColor)
                    }
                },
                modifier = Modifier.testTag("save_goal_button")
            ) { Text("Create Goal") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContributeSavingsDialog(
    goal: SavingsGoalEntity,
    wallets: List<WalletEntity>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onContribute: (amountCents: Long, walletId: Long?) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var selectedWalletId by remember { mutableStateOf<Long?>(wallets.firstOrNull()?.id) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Contribute to ${goal.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorText = null },
                    label = { Text("Contribution ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (wallets.isNotEmpty()) {
                    Text("Deduct from Wallet (Optional)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedWalletId == null,
                            onClick = { selectedWalletId = null },
                            label = { Text("Track Only") }
                        )
                        wallets.forEach { w ->
                            FilterChip(
                                selected = selectedWalletId == w.id,
                                onClick = { selectedWalletId = w.id },
                                label = { Text(w.name) }
                            )
                        }
                    }
                }
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = FinanceFormatters.parseAmountToCents(amountText)
                    if (cents == null || cents <= 0L) errorText = "Enter a valid amount."
                    else onContribute(cents, selectedWalletId)
                }
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoanPaymentDialog(
    loan: LoanDueEntity,
    wallets: List<WalletEntity>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onRecordPayment: (paymentCents: Long, walletId: Long?) -> Unit
) {
    val remaining = (loan.principalCents - loan.settledCents).coerceAtLeast(0L)
    var amountText by remember {
        mutableStateOf(String.format(Locale.US, "%.2f", remaining / 100.0))
    }
    var selectedWalletId by remember { mutableStateOf<Long?>(wallets.firstOrNull()?.id) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val isLent = LoanDirection.fromRaw(loan.direction) == LoanDirection.LENT

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isLent) "Collect from ${loan.counterparty}" else "Pay ${loan.counterparty}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Remaining: ${FinanceFormatters.formatCents(remaining, currencySymbol)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorText = null },
                    label = { Text("Payment Amount ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (wallets.isNotEmpty()) {
                    Text(
                        text = if (isLent) "Deposit into Wallet (Optional)" else "Pay from Wallet (Optional)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedWalletId == null,
                            onClick = { selectedWalletId = null },
                            label = { Text("Record Only") }
                        )
                        wallets.forEach { w ->
                            FilterChip(
                                selected = selectedWalletId == w.id,
                                onClick = { selectedWalletId = w.id },
                                label = { Text(w.name) }
                            )
                        }
                    }
                }
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = FinanceFormatters.parseAmountToCents(amountText)
                    if (cents == null || cents <= 0L) errorText = "Enter a valid payment."
                    else onRecordPayment(cents, selectedWalletId)
                }
            ) { Text("Record Payment") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun CurrencyPickerDialog(
    currentSymbol: String,
    onDismiss: () -> Unit,
    onSelectCurrency: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var customInput by remember { mutableStateOf("") }

    val filtered = remember(search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) SupportedCurrencies.all
        else SupportedCurrencies.all.filter {
            it.code.lowercase().contains(q) ||
                it.name.lowercase().contains(q) ||
                it.symbol.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Currency Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Custom Currency Input + Apply
                Text(
                    text = "Set Custom Currency",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { if (it.length <= 6) customInput = it },
                        placeholder = { Text("e.g., ৳, CHF, BTC") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_currency_input")
                    )
                    Button(
                        enabled = customInput.isNotBlank(),
                        onClick = {
                            onSelectCurrency(customInput.trim())
                            onDismiss()
                        },
                        modifier = Modifier.testTag("apply_custom_currency_button")
                    ) {
                        Text("Apply")
                    }
                }
                if (customInput.isNotBlank()) {
                    Text(
                        text = "Preview: ${FinanceFormatters.formatCents(125000L, customInput.trim())}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                HorizontalDivider()

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search 30+ world currencies...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("currency_search_input")
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                ) {
                    items(filtered, key = { it.code }) { option ->
                        val isSelected = currentSymbol == option.symbol
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectCurrency(option.symbol)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                ) {
                                    Text(
                                        text = option.symbol,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(option.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(option.code, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun UserNameEditorDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Display Name") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Greeting Name") },
                placeholder = { Text("e.g., Personal Account") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name)
                    onDismiss()
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun RestoreConfirmationDialog(
    snapshot: LedgerFlowBackupSnapshot,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restore Backup?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Backup exported on ${FinanceFormatters.formatDateTime(snapshot.exportedAtMillis)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text("• ${snapshot.wallets.size} wallets", style = MaterialTheme.typography.bodySmall)
                Text("• ${snapshot.transactions.size} transactions", style = MaterialTheme.typography.bodySmall)
                Text("• ${snapshot.budgets.size} monthly budgets", style = MaterialTheme.typography.bodySmall)
                Text("• ${snapshot.savingsGoals.size} savings goals", style = MaterialTheme.typography.bodySmall)
                Text("• ${snapshot.loansDues.size} loans & dues", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "This replaces your current local data with the backup contents.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text("Restore Data") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SyncConflictDialog(
    conflict: SyncConflictState,
    onUseCloudVersion: () -> Unit,
    onKeepThisDevice: () -> Unit,
    onSaveJsonFirst: () -> Unit,
    onDismiss: () -> Unit
) {
    val remote = conflict.remote
    val remoteSource = remote.sourceDeviceName.ifBlank { "Another device" }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Sync Conflict Detected") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Both this device and Google Drive have unsynced changes. Choose which copy to keep:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Cloud, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Google Drive ($remoteSource)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Updated ${FinanceFormatters.formatDateTime(remote.exportedAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${remote.wallets.size} wallets • ${remote.transactions.size} entries • ${remote.loansDues.size} loans",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = "This Device",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (conflict.localLastEditMillis > 0L) {
                            Text(
                                text = "Edited ${FinanceFormatters.formatDateTime(conflict.localLastEditMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${conflict.localWalletCount} wallets • ${conflict.localTransactionCount} entries • ${conflict.localLoanCount} loans",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onUseCloudVersion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("conflict_use_cloud_button")
                    ) {
                        Text("Use Cloud Version")
                    }
                    OutlinedButton(
                        onClick = onKeepThisDevice,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("conflict_keep_local_button")
                    ) {
                        Text("Keep This Device & Upload")
                    }
                    TextButton(
                        onClick = onSaveJsonFirst,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("conflict_export_json_button")
                    ) {
                        Text("Save Local JSON First")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Decide Later") }
        }
    )
}

