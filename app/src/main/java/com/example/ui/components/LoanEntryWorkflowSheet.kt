package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.LoanDueEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.model.LoanCategory
import com.example.data.model.LoanDirection
import com.example.data.model.LoanStatus
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoFigureLarge
import com.example.ui.theme.MonoFigureSmall
import com.example.util.FinanceFormatters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanEntryWorkflowSheet(
    wallets: List<WalletEntity>,
    currencySymbol: String,
    initialLoan: LoanDueEntity? = null,
    onDismiss: () -> Unit,
    onSave: (
        direction: LoanDirection,
        category: LoanCategory,
        counterparty: String,
        principalCents: Long,
        timestampMillis: Long,
        affectWallet: Boolean,
        walletId: Long?,
        note: String
    ) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialLoan != null

    var step by remember(initialLoan?.id) { mutableIntStateOf(0) } // 0 = Category/Direction/Amount, 1 = Details/Wallet, 2 = Preview
    var category by remember(initialLoan?.id) {
        mutableStateOf(
            if (initialLoan != null) LoanCategory.fromRaw(initialLoan.category) else LoanCategory.PERSONAL
        )
    }
    var direction by remember(initialLoan?.id) {
        mutableStateOf(
            if (initialLoan != null) LoanDirection.fromRaw(initialLoan.direction) else LoanDirection.LENT
        )
    }
    var amountExpr by remember(initialLoan?.id) {
        mutableStateOf(
            if (initialLoan != null && initialLoan.principalCents > 0L) {
                formatLoanEditableCents(initialLoan.principalCents)
            } else {
                ""
            }
        )
    }
    var timestampMillis by remember(initialLoan?.id) {
        mutableLongStateOf(initialLoan?.createdAtMillis ?: System.currentTimeMillis())
    }
    var isCustomDateSelected by remember(initialLoan?.id) { mutableStateOf(isEditing) }

    var counterparty by remember(initialLoan?.id) { mutableStateOf(initialLoan?.counterparty.orEmpty()) }
    var affectWallet by remember(initialLoan?.id) {
        mutableStateOf(initialLoan?.affectWallet ?: wallets.isNotEmpty())
    }
    var selectedWalletId by remember(initialLoan?.id, wallets) {
        mutableLongStateOf(initialLoan?.walletId ?: wallets.firstOrNull()?.id ?: 0L)
    }
    var note by remember(initialLoan?.id) { mutableStateOf(initialLoan?.note.orEmpty()) }

    var showDateTimeDialog by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val evaluatedCents = remember(amountExpr) {
        FinanceFormatters.evaluateAmountExpression(amountExpr)
    }

    val selectedWallet = wallets.firstOrNull { it.id == selectedWalletId }

    val headerTitle = when (step) {
        0 -> if (isEditing) "Edit Loan/Due" else "Add Loan/Due"
        1 -> if (isEditing) "Edit Details" else "Loan Details"
        else -> if (isEditing) "Confirm Changes" else "Confirm Loan/Due"
    }

    val categoryOptions = remember(initialLoan?.category) {
        if (initialLoan != null && LoanCategory.fromRaw(initialLoan.category) == LoanCategory.OTHERS) {
            listOf(LoanCategory.PERSONAL, LoanCategory.SHOP_DUE, LoanCategory.BANK, LoanCategory.OTHERS)
        } else {
            listOf(LoanCategory.PERSONAL, LoanCategory.SHOP_DUE, LoanCategory.BANK)
        }
    }

    val counterpartyPlaceholder = when (category) {
        LoanCategory.PERSONAL -> "Person Name"
        LoanCategory.SHOP_DUE -> "Shop / Store Name"
        LoanCategory.BANK -> "Bank / MFS Name"
        LoanCategory.OTHERS -> "Person or Entity Name"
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
            // Top Header: Title + Date/Time Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showDateTimeDialog = true }
                        .testTag("loan_date_time_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = "Select Date & Time",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (!isCustomDateSelected && step == 0) {
                                "Now • ${FinanceFormatters.formatChipDateTime(timestampMillis).substringAfter("• ")}"
                            } else {
                                FinanceFormatters.formatChipDateTime(timestampMillis)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3-step indicator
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
                    // Category Selector Strip: P2P | Shop Due | Bank/MFS
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp)
                        ) {
                            categoryOptions.forEach { cat ->
                                val selected = category == cat
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) financeColors.heroCard else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            category = cat
                                            if (cat != LoanCategory.PERSONAL) {
                                                direction = LoanDirection.BORROWED
                                            }
                                        }
                                        .testTag("loan_cat_${cat.name.lowercase()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 11.dp)
                                    ) {
                                        Text(
                                            text = cat.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Direction Strip: ↑ Given | ↓ Taken (only applicable for P2P)
                    AnimatedVisibility(visible = category == LoanCategory.PERSONAL) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp)
                                ) {
                                    LoanDirection.entries.forEach { dir ->
                                        val selected = direction == dir
                                        val activeBg = if (dir == LoanDirection.LENT) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            financeColors.income
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) activeBg else Color.Transparent,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { direction = dir }
                                                .testTag("loan_dir_${dir.name.lowercase()}")
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(vertical = 11.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (dir == LoanDirection.LENT) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                                    contentDescription = null,
                                                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = dir.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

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
                                    modifier = Modifier.testTag("loan_amount_display")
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
                            val minSettled = initialLoan?.settledCents ?: 0L
                            when {
                                evaluatedCents == null || evaluatedCents <= 0L ->
                                    errorText = "Enter an amount greater than zero."
                                isEditing && minSettled > 0L && evaluatedCents < minSettled ->
                                    errorText = "Amount cannot be less than already paid (${FinanceFormatters.formatCents(minSettled, currencySymbol)})."
                                else -> {
                                    errorText = null
                                    step = 1
                                }
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("loan_step1_next")
                    ) {
                        Text(
                            text = "Next Step",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                1 -> {
                    OutlinedTextField(
                        value = counterparty,
                        onValueChange = { counterparty = it; errorText = null },
                        placeholder = { Text(counterpartyPlaceholder) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("loan_counterparty_input")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Affect Wallet Balance Card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = financeColors.cardElevated,
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Affect Wallet Balance",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = when {
                                        isEditing -> "Locked while editing so existing wallet balances and ledger history stay intact"
                                        wallets.isEmpty() -> "No wallets available — loan will be tracked without wallet impact"
                                        affectWallet -> "Adds/deducts this loan amount in the selected wallet now"
                                        else -> "Off — won't affect any wallet balance or appear in Ledger History"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = if (isEditing) initialLoan!!.affectWallet else affectWallet && wallets.isNotEmpty(),
                                enabled = !isEditing && wallets.isNotEmpty(),
                                onCheckedChange = { affectWallet = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("loan_affect_wallet_switch")
                            )
                        }
                    }

                    AnimatedVisibility(visible = !isEditing && affectWallet && wallets.isNotEmpty()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Select Wallet",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                wallets.forEach { w ->
                                    val selected = w.id == selectedWalletId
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
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { selectedWalletId = w.id }
                                            .testTag("loan_wallet_${w.id}")
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                        ) {
                                            Text(
                                                text = w.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = FinanceFormatters.formatCents(w.balanceCents, currencySymbol),
                                                style = MonoFigureSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        placeholder = { Text("Note (Optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("loan_note_input")
                    )

                    if (errorText != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorText!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { step = 0; errorText = null },
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, financeColors.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Text("Back", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                when {
                                    counterparty.isBlank() -> errorText = "Enter $counterpartyPlaceholder."
                                    else -> {
                                        errorText = null
                                        step = 2
                                    }
                                }
                            },
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("loan_step2_preview")
                        ) {
                            Text("Preview", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                else -> {
                    val principalCents = evaluatedCents ?: 0L
                    val accent = if (direction == LoanDirection.LENT) MaterialTheme.colorScheme.primary else financeColors.income
                    val effectiveAffectWallet = affectWallet && selectedWallet != null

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
                                val badgeLabel = if (category == LoanCategory.PERSONAL) {
                                    "${direction.label.uppercase()} • ${category.label.uppercase()}"
                                } else {
                                    "PAYABLE • ${category.label.uppercase()}"
                                }
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = FinanceFormatters.formatCents(principalCents, currencySymbol),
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
                            PreviewRow("Counterparty", counterparty.trim())
                            PreviewRow("Category", category.label)
                            PreviewRow(
                                label = "Wallet Balance",
                                value = if (isEditing) {
                                    if (initialLoan!!.affectWallet) {
                                        val wName = selectedWallet?.name ?: "Linked wallet"
                                        "$wName (unchanged)"
                                    } else {
                                        "No wallet impact"
                                    }
                                } else if (effectiveAffectWallet) {
                                    val sign = if (direction == LoanDirection.LENT) "-" else "+"
                                    "${selectedWallet!!.name} ($sign${FinanceFormatters.formatCents(principalCents, currencySymbol)})"
                                } else {
                                    "No wallet impact"
                                }
                            )
                            PreviewRow(
                                label = "Ledger History",
                                value = if (if (isEditing) initialLoan!!.affectWallet else effectiveAffectWallet) {
                                    "Included"
                                } else {
                                    "Hidden (Loan ledger only)"
                                }
                            )
                            if (isEditing && initialLoan!!.settledCents > 0L) {
                                val nextStatus = if (initialLoan.settledCents >= principalCents) {
                                    LoanStatus.SETTLED
                                } else {
                                    LoanStatus.PARTIAL
                                }
                                PreviewRow(
                                    label = "Already Paid",
                                    value = FinanceFormatters.formatCents(initialLoan.settledCents, currencySymbol)
                                )
                                PreviewRow(
                                    label = "Status",
                                    value = nextStatus.label
                                )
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
                            shape = RoundedCornerShape(24.dp),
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
                                    direction,
                                    category,
                                    counterparty.trim(),
                                    principalCents,
                                    timestampMillis,
                                    effectiveAffectWallet,
                                    if (effectiveAffectWallet) selectedWallet?.id else null,
                                    note.trim()
                                )
                            },
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(52.dp)
                                .testTag("save_loan_button")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isEditing) "Save Changes" else "Confirm & Save", fontWeight = FontWeight.Bold)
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
}

private fun formatLoanEditableCents(cents: Long): String {
    val whole = cents / 100L
    val rem = cents % 100L
    return if (rem == 0L) whole.toString() else String.format(Locale.US, "%.2f", cents / 100.0)
}
