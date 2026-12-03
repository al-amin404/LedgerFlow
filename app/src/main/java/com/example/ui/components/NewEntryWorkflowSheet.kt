package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.TransactionType
import com.example.data.model.WalletType
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoFigureLarge
import com.example.ui.theme.MonoFigureMedium
import com.example.ui.theme.MonoFigureSmall
import com.example.ui.theme.WalletSwatches
import com.example.util.FinanceFormatters
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewEntryWorkflowSheet(
    wallets: List<WalletEntity>,
    expenseCategories: List<CategoryEntity>,
    incomeCategories: List<CategoryEntity>,
    initialType: TransactionType = TransactionType.EXPENSE,
    initialTransaction: TransactionEntity? = null,
    currencySymbol: String,
    onAddCustomCategory: (name: String, group: CategoryGroup, colorHex: Long, iconKey: String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        walletId: Long,
        destinationWalletId: Long?,
        type: TransactionType,
        category: String,
        amountCents: Long,
        feeCents: Long,
        note: String,
        timestampMillis: Long
    ) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val txType = initialTransaction?.let { TransactionType.fromRaw(it.type) } ?: initialType
    var step by remember { mutableIntStateOf(0) } // 0 = Amount/Wallet, 1 = Category/Note, 2 = Preview

    var amountExpr by remember {
        mutableStateOf(
            initialTransaction?.let {
                val whole = it.amountCents / 100
                val rem = it.amountCents % 100
                if (rem == 0L) whole.toString() else String.format(Locale.US, "%.2f", it.amountCents / 100.0)
            } ?: ""
        )
    }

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

    val categoryList = remember(txType, expenseCategories, incomeCategories) {
        if (txType == TransactionType.INCOME) {
            incomeCategories.ifEmpty {
                listOf(
                    CategoryEntity(name = "Salary", groupType = CategoryGroup.INCOME.name, colorHex = 0xFF10B981, iconKey = "SALARY"),
                    CategoryEntity(name = "Business", groupType = CategoryGroup.INCOME.name, colorHex = 0xFFA855F7, iconKey = "BUSINESS"),
                    CategoryEntity(name = "Freelance", groupType = CategoryGroup.INCOME.name, colorHex = 0xFF06B6D4, iconKey = "FREELANCE"),
                    CategoryEntity(name = "Other Income", groupType = CategoryGroup.INCOME.name, colorHex = 0xFF64748B, iconKey = "OTHER")
                )
            }
        } else {
            expenseCategories.ifEmpty {
                listOf(
                    CategoryEntity(name = "Food", groupType = CategoryGroup.EXPENSE.name, colorHex = 0xFFF59E0B, iconKey = "FOOD"),
                    CategoryEntity(name = "Transport", groupType = CategoryGroup.EXPENSE.name, colorHex = 0xFF0EA5E9, iconKey = "TRANSPORT"),
                    CategoryEntity(name = "Bills & Utilities", groupType = CategoryGroup.EXPENSE.name, colorHex = 0xFF64748B, iconKey = "BILLS"),
                    CategoryEntity(name = "Shopping", groupType = CategoryGroup.EXPENSE.name, colorHex = 0xFF8B5CF6, iconKey = "SHOPPING"),
                    CategoryEntity(name = "Other Expense", groupType = CategoryGroup.EXPENSE.name, colorHex = 0xFF78716C, iconKey = "OTHER")
                )
            }
        }
    }

    var selectedCategory by remember(txType) {
        mutableStateOf(
            initialTransaction?.category ?: categoryList.firstOrNull()?.name ?: "Other"
        )
    }
    var note by remember { mutableStateOf(initialTransaction?.note ?: "") }
    var timestampMillis by remember {
        mutableLongStateOf(initialTransaction?.timestampMillis ?: System.currentTimeMillis())
    }
    var isCustomDateSelected by remember { mutableStateOf(initialTransaction != null) }

    var feeText by remember {
        mutableStateOf(
            if (initialTransaction != null && initialTransaction.feeCents > 0L) {
                String.format(Locale.US, "%.2f", initialTransaction.feeCents / 100.0)
            } else ""
        )
    }
    var feeManuallyEdited by remember { mutableStateOf(initialTransaction != null) }

    var showDateTimeDialog by remember { mutableStateOf(false) }
    var showQuickCategoryDialog by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val evaluatedCents = remember(amountExpr) {
        FinanceFormatters.evaluateAmountExpression(amountExpr)
    }

    val sourceWallet = wallets.firstOrNull { it.id == selectedWalletId }
    val destWallet = wallets.firstOrNull { it.id == destinationWalletId }

    LaunchedEffect(txType, selectedWalletId, evaluatedCents) {
        if (txType == TransactionType.TRANSFER && !feeManuallyEdited) {
            val amt = evaluatedCents ?: 0L
            val autoFee = FinanceFormatters.computeTransferFeeCents(sourceWallet, amt)
            feeText = if (autoFee > 0L) String.format(Locale.US, "%.2f", autoFee / 100.0) else ""
        }
    }

    val titleText = when {
        step == 1 -> if (txType == TransactionType.TRANSFER) "Transfer Fee & Note" else "Category & Note"
        step == 2 -> "Confirm ${txType.label}"
        initialTransaction != null -> "Edit ${txType.label}"
        else -> when (txType) {
            TransactionType.INCOME -> "Add Income"
            TransactionType.EXPENSE -> "Add Expense"
            TransactionType.TRANSFER -> "Transfer"
        }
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
                .padding(bottom = 20.dp)
        ) {
            // Header: Title + Date/Time Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isCustomDateSelected || step > 0) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        financeColors.cardElevated
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isCustomDateSelected || step > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else financeColors.cardBorder
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showDateTimeDialog = true }
                        .testTag("entry_date_time_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = if (isCustomDateSelected || step > 0) Icons.Rounded.CalendarToday else Icons.Rounded.Schedule,
                            contentDescription = "Select Date & Time",
                            tint = if (isCustomDateSelected || step > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (!isCustomDateSelected && step == 0) "Now" else FinanceFormatters.formatChipDateTime(timestampMillis),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isCustomDateSelected || step > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3-step horizontal bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                repeat(3) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx <= step) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (step) {
                0 -> {
                    // Amount Display Card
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
                                val displayString = if (amountExpr.isEmpty()) "$currencySymbol 0" else "$currencySymbol $amountExpr"
                                Text(
                                    text = displayString,
                                    style = MonoFigureLarge.copy(fontSize = 26.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("entry_amount_display")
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

                    Spacer(modifier = Modifier.height(14.dp))

                    // Wallet Selection
                    Text(
                        text = if (txType == TransactionType.TRANSFER) "FROM WALLET" else "SELECT WALLET",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    WalletSelectorPillRow(
                        wallets = wallets,
                        selectedId = selectedWalletId,
                        onSelect = {
                            selectedWalletId = it
                            errorText = null
                        }
                    )

                    if (txType == TransactionType.TRANSFER) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "TO WALLET",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        WalletSelectorPillRow(
                            wallets = wallets,
                            selectedId = destinationWalletId,
                            onSelect = {
                                destinationWalletId = it
                                errorText = null
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4x4 Calculator Keypad
                    CalculatorKeypad(
                        onKeyPress = { key ->
                            errorText = null
                            when (key) {
                                "BACK" -> if (amountExpr.isNotEmpty()) amountExpr = amountExpr.dropLast(1)
                                ".", "+", "-", "×", "÷" -> {
                                    if (amountExpr.isNotEmpty()) {
                                        val last = amountExpr.last()
                                        val ops = setOf('+', '-', '×', '÷', '.')
                                        if (last in ops) {
                                            amountExpr = amountExpr.dropLast(1) + key
                                        } else if (key != "." || !amountExpr.substringAfterLast('+').substringAfterLast('-').substringAfterLast('×').substringAfterLast('÷').contains('.')) {
                                            amountExpr += key
                                        }
                                    } else if (key == ".") {
                                        amountExpr = "0."
                                    }
                                }
                                else -> {
                                    if (amountExpr == "0") amountExpr = key
                                    else if (amountExpr.length < 18) amountExpr += key
                                }
                            }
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

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            when {
                                wallets.isEmpty() -> errorText = "Create a wallet first."
                                evaluatedCents == null || evaluatedCents <= 0L -> errorText = "Enter an amount greater than zero."
                                txType == TransactionType.TRANSFER && selectedWalletId == destinationWalletId ->
                                    errorText = "Select two different wallets for transfer."
                                else -> {
                                    errorText = null
                                    step = 1
                                }
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("entry_step1_next")
                    ) {
                        Text(
                            text = "Next",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                1 -> {
                    if (txType == TransactionType.TRANSFER) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = financeColors.transferBg,
                            border = BorderStroke(1.dp, financeColors.transfer.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                                    contentDescription = null,
                                    tint = financeColors.transfer
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "${sourceWallet?.name ?: "Wallet"} → ${destWallet?.name ?: "Wallet"}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = FinanceFormatters.formatCents(evaluatedCents ?: 0L, currencySymbol),
                                    style = MonoFigureSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = financeColors.transfer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = feeText,
                            onValueChange = { feeText = it; feeManuallyEdited = true },
                            label = { Text("Transfer Fee ($currencySymbol) • Auto from wallet") },
                            placeholder = { Text("0.00") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tx_fee_input")
                        )
                    } else {
                        Text(
                            text = "SELECT CATEGORY",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        // 4-column category grid + "+ New" button
                        val rows = remember(categoryList) {
                            (categoryList.map<CategoryEntity, CategoryEntity?> { it } + null).chunked(4)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    rowItems.forEach { cat ->
                                        if (cat != null) {
                                            val catColor = Color(cat.colorHex)
                                            val isSelected = selectedCategory == cat.name
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { selectedCategory = cat.name }
                                                    .padding(vertical = 4.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(54.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(
                                                            if (isSelected) catColor.copy(alpha = 0.22f)
                                                            else catColor.copy(alpha = 0.1f)
                                                        )
                                                        .border(
                                                            width = if (isSelected) 2.dp else 1.dp,
                                                            color = if (isSelected) catColor else catColor.copy(alpha = 0.22f),
                                                            shape = RoundedCornerShape(16.dp)
                                                        )
                                                ) {
                                                    Icon(
                                                        imageVector = FinanceIcons.categoryIcon(cat.iconKey),
                                                        contentDescription = cat.name,
                                                        tint = catColor,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = cat.name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        } else {
                                            // "+ New" category tile
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { showQuickCategoryDialog = true }
                                                    .padding(vertical = 4.dp)
                                                    .testTag("entry_new_category_tile")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(54.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(financeColors.cardElevated)
                                                        .border(1.dp, financeColors.cardBorder, RoundedCornerShape(16.dp))
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Add,
                                                        contentDescription = "New Category",
                                                        tint = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "New",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                    repeat(4 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "ADDITIONAL DETAILS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        placeholder = { Text("Note (Optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { step = 0 },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, financeColors.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Text("Back", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { step = 2 },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1.6f)
                                .height(52.dp)
                                .testTag("entry_step2_preview")
                        ) {
                            Text("Preview", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                else -> {
                    val finalAmtCents = evaluatedCents ?: 0L
                    val parsedFeeCents = if (txType == TransactionType.TRANSFER && feeText.isNotBlank()) {
                        FinanceFormatters.parseAmountToCents(feeText) ?: 0L
                    } else 0L
                    val accent = when (txType) {
                        TransactionType.INCOME -> financeColors.income
                        TransactionType.EXPENSE -> financeColors.expense
                        TransactionType.TRANSFER -> financeColors.transfer
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = financeColors.cardElevated,
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(18.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = txType.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = FinanceFormatters.formatCents(finalAmtCents, currencySymbol),
                                style = MonoFigureLarge,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                            Text(
                                text = FinanceFormatters.formatFullTicketDate(timestampMillis),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(color = financeColors.cardBorder)
                            PreviewRow("Wallet", sourceWallet?.name ?: "Wallet")
                            if (txType == TransactionType.TRANSFER && destWallet != null) {
                                PreviewRow("To Wallet", destWallet.name)
                                if (parsedFeeCents > 0L) {
                                    PreviewRow("Transfer Fee", FinanceFormatters.formatCents(parsedFeeCents, currencySymbol))
                                }
                            } else {
                                PreviewRow("Category", selectedCategory)
                            }
                            if (note.isNotBlank()) {
                                PreviewRow("Note", note.trim())
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { step = 1 },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, financeColors.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Text("Back", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                onSave(
                                    selectedWalletId,
                                    if (txType == TransactionType.TRANSFER) destinationWalletId else null,
                                    txType,
                                    if (txType == TransactionType.TRANSFER) "Transfer" else selectedCategory,
                                    finalAmtCents,
                                    parsedFeeCents,
                                    note.trim(),
                                    timestampMillis
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1.6f)
                                .height(52.dp)
                                .testTag("save_tx_button")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (initialTransaction == null) "Confirm & Save" else "Update Entry",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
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

    if (showQuickCategoryDialog) {
        QuickCategoryCreatorDialog(
            group = if (txType == TransactionType.INCOME) CategoryGroup.INCOME else CategoryGroup.EXPENSE,
            onDismiss = { showQuickCategoryDialog = false },
            onCreate = { name, colorHex, iconKey ->
                val group = if (txType == TransactionType.INCOME) CategoryGroup.INCOME else CategoryGroup.EXPENSE
                onAddCustomCategory(name, group, colorHex, iconKey)
                selectedCategory = name
                showQuickCategoryDialog = false
            }
        )
    }
}

@Composable
private fun WalletSelectorPillRow(
    wallets: List<WalletEntity>,
    selectedId: Long,
    onSelect: (Long) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        wallets.forEach { w ->
            val selected = w.id == selectedId
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else financeColors.cardElevated,
                border = BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else financeColors.cardBorder
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(w.id) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = FinanceIcons.walletIcon(WalletType.fromRaw(w.type)),
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = w.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun CalculatorKeypad(
    onKeyPress: (String) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val rows = listOf(
        listOf("1", "2", "3", "÷"),
        listOf("4", "5", "6", "×"),
        listOf("7", "8", "9", "-"),
        listOf(".", "0", "BACK", "+")
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    row.forEach { key ->
                        val isOp = key in setOf("÷", "×", "-", "+")
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isOp) MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                                    else Color.Transparent
                                )
                                .clickable { onKeyPress(key) }
                                .testTag("calc_key_$key")
                        ) {
                            if (key == "BACK") {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Backspace",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = if (isOp) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isOp) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PreviewRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomDateTimeDialog(
    initialMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val cal = remember(initialMillis) {
        Calendar.getInstance().apply { timeInMillis = initialMillis }
    }

    var year by remember { mutableIntStateOf(cal.get(Calendar.YEAR)) }
    var month by remember { mutableIntStateOf(cal.get(Calendar.MONTH)) }
    var day by remember { mutableIntStateOf(cal.get(Calendar.DAY_OF_MONTH)) }
    var hour24 by remember { mutableIntStateOf(cal.get(Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableIntStateOf(cal.get(Calendar.MINUTE)) }
    var showCalendarPicker by remember { mutableStateOf(false) }

    fun buildCurrentMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun shiftDays(delta: Int) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            add(Calendar.DAY_OF_MONTH, delta)
        }
        year = c.get(Calendar.YEAR)
        month = c.get(Calendar.MONTH)
        day = c.get(Calendar.DAY_OF_MONTH)
    }

    fun applyPreset(daysOffset: Int, resetToCurrentTime: Boolean) {
        val now = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, daysOffset) }
        year = now.get(Calendar.YEAR)
        month = now.get(Calendar.MONTH)
        day = now.get(Calendar.DAY_OF_MONTH)
        if (resetToCurrentTime) {
            hour24 = now.get(Calendar.HOUR_OF_DAY)
            minute = now.get(Calendar.MINUTE)
        }
    }

    val isPm = hour24 >= 12
    val displayHour12 = when (val h = hour24 % 12) {
        0 -> 12
        else -> h
    }
    val currentDateMillis = buildCurrentMillis()
    val formattedTime = remember(hour24, minute) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(currentDateMillis))
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(18.dp)
            ) {
                // Header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Select Date & Time",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Quick Preset Pills: Yesterday | Today | Now
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        "Yesterday" to { applyPreset(-1, false) },
                        "Today" to { applyPreset(0, false) },
                        "Now" to { applyPreset(0, true) }
                    ).forEach { (label, action) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = financeColors.cardElevated,
                            border = BorderStroke(1.dp, financeColors.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { action() }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Date Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = financeColors.cardElevated,
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Date",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showCalendarPicker = true }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = "Open Calendar",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Calendar",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = { shiftDays(-1) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day")
                            }

                            Text(
                                text = FinanceFormatters.formatPickerDayDate(currentDateMillis),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            IconButton(
                                onClick = { shiftDays(1) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
                            }
                        }
                    }
                }

                // Time Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = financeColors.cardElevated,
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Time",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Hour Stepper
                            TimeStepperColumn(
                                label = "Hour",
                                valueText = String.format(Locale.US, "%02d", displayHour12),
                                onIncrement = {
                                    val base = if (isPm) 12 else 0
                                    val next12 = if (displayHour12 == 12) 1 else displayHour12 + 1
                                    hour24 = base + (if (next12 == 12) 0 else next12)
                                },
                                onDecrement = {
                                    val base = if (isPm) 12 else 0
                                    val prev12 = if (displayHour12 == 1) 12 else displayHour12 - 1
                                    hour24 = base + (if (prev12 == 12) 0 else prev12)
                                },
                                modifier = Modifier.weight(1f)
                            )

                            Text(
                                text = ":",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )

                            // Minute Stepper
                            TimeStepperColumn(
                                label = "Minute",
                                valueText = String.format(Locale.US, "%02d", minute),
                                onIncrement = { minute = (minute + 1) % 60 },
                                onDecrement = { minute = if (minute == 0) 59 else minute - 1 },
                                modifier = Modifier.weight(1f)
                            )

                            // AM / PM Toggle Stack
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(4.dp)
                                ) {
                                    listOf(false to "AM", true to "PM").forEach { (pmTarget, label) ->
                                        val selected = isPm == pmTarget
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    if (pmTarget && hour24 < 12) hour24 += 12
                                                    else if (!pmTarget && hour24 >= 12) hour24 -= 12
                                                }
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Cancel / Done
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { onConfirm(buildCurrentMillis()) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showCalendarPicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = currentDateMillis)
        DatePickerDialog(
            onDismissRequest = { showCalendarPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { pickedUtcMillis ->
                            val pickedCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = pickedUtcMillis
                            }
                            year = pickedCal.get(Calendar.YEAR)
                            month = pickedCal.get(Calendar.MONTH)
                            day = pickedCal.get(Calendar.DAY_OF_MONTH)
                        }
                        showCalendarPicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showCalendarPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun TimeStepperColumn(
    label: String,
    valueText: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onIncrement)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = valueText,
                style = MonoFigureMedium.copy(fontSize = 22.sp),
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onDecrement)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Text(
                        text = "−",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickCategoryCreatorDialog(
    group: CategoryGroup,
    onDismiss: () -> Unit,
    onCreate: (name: String, colorHex: Long, iconKey: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedColor by remember { mutableLongStateOf(WalletSwatches.first()) }
    var selectedIconKey by remember { mutableStateOf("OTHER") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New ${group.label} Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("Category Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    WalletSwatches.forEach { swatch ->
                        val active = selectedColor == swatch
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .then(
                                    if (active) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                )
                                .clickable { selectedColor = swatch }
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FinanceIcons.categoryIconKeys.forEach { (key, icon) ->
                            val active = selectedIconKey == key
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) Color(selectedColor).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedIconKey = key }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = key,
                                        tint = if (active) Color(selectedColor) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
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
                    if (name.isBlank()) errorText = "Enter a category name."
                    else onCreate(name.trim(), selectedColor, selectedIconKey)
                }
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
