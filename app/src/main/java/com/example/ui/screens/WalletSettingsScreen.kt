package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.WalletEntity
import com.example.data.model.FeeType
import com.example.data.model.WalletType
import com.example.ui.components.FinanceIcons
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoFigureSmall
import com.example.ui.theme.WalletSwatches
import com.example.ui.viewmodel.LedgerUiState
import com.example.util.FinanceFormatters
import java.util.Locale

@Composable
fun WalletSettingsScreen(
    state: LedgerUiState,
    onBack: () -> Unit,
    onSaveWallet: (
        existingId: Long,
        name: String,
        type: WalletType,
        balanceCents: Long,
        colorHex: Long,
        feeType: FeeType,
        feeValue: Double
    ) -> Unit,
    onDeleteWallet: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val currency = state.preferences.currencySymbol

    var editorExpanded by remember { mutableStateOf(state.wallets.isEmpty()) }
    var editingWalletId by remember { mutableLongStateOf(0L) }
    var walletName by remember { mutableStateOf("") }
    var openingBalanceText by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(WalletType.MFS) }
    var selectedColor by remember { mutableLongStateOf(WalletSwatches.first()) }
    var selectedFeeType by remember { mutableStateOf(FeeType.PERCENT) }
    var feeValueText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun resetEditor() {
        editingWalletId = 0L
        walletName = ""
        openingBalanceText = ""
        selectedType = WalletType.MFS
        selectedColor = WalletSwatches.first()
        selectedFeeType = FeeType.PERCENT
        feeValueText = ""
        errorText = null
    }

    fun startEdit(wallet: WalletEntity) {
        editingWalletId = wallet.id
        walletName = wallet.name
        openingBalanceText = String.format(Locale.US, "%.2f", wallet.balanceCents / 100.0)
        selectedType = WalletType.fromRaw(wallet.type)
        selectedColor = wallet.colorHex
        selectedFeeType = FeeType.fromRaw(wallet.feeType)
        feeValueText = if (wallet.feeValue > 0.0) wallet.feeValue.toString() else ""
        errorText = null
        editorExpanded = true
    }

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
            // Top bar
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, financeColors.cardBorder, CircleShape)
                            .testTag("wallet_settings_back")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = "Wallet Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Header Info Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Wallet & Transfer Fee Settings",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Manage your wallets and automatic transfer fees",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Section Header
            item {
                Text(
                    text = "Configured Wallets (${state.wallets.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            items(state.wallets, key = { it.id }) { wallet ->
                val walletType = WalletType.fromRaw(wallet.type)
                val accent = Color(wallet.colorHex)
                val feeType = FeeType.fromRaw(wallet.feeType)
                val feeSummary = when {
                    wallet.feeValue <= 0.0 -> null
                    feeType == FeeType.PERCENT -> "Fee: ${wallet.feeValue}%"
                    else -> "Fee: ${FinanceFormatters.formatCents((wallet.feeValue * 100.0).toLong(), currency)}"
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f))
                                .border(1.dp, accent.copy(alpha = 0.28f), CircleShape)
                        ) {
                            Icon(
                                imageVector = FinanceIcons.walletIcon(walletType),
                                contentDescription = walletType.label,
                                tint = accent,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = wallet.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = walletType.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Balance: ${FinanceFormatters.formatCents(wallet.balanceCents, currency)}",
                                style = MonoFigureSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (feeSummary != null) {
                                Text(
                                    text = feeSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        IconButton(
                            onClick = { startEdit(wallet) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit wallet",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                if (editingWalletId == wallet.id) resetEditor()
                                onDeleteWallet(wallet.id)
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete wallet",
                                tint = financeColors.expense,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // Inline Add / Edit Wallet Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (editorExpanded) Icons.Rounded.RemoveCircleOutline else Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (editingWalletId == 0L) "Add New Wallet" else "Edit Wallet",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            TextButton(
                                onClick = {
                                    if (editorExpanded && editingWalletId != 0L) {
                                        resetEditor()
                                    }
                                    editorExpanded = !editorExpanded
                                }
                            ) {
                                Text(
                                    text = if (editorExpanded) "Hide" else "Open",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        AnimatedVisibility(visible = editorExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedTextField(
                                    value = walletName,
                                    onValueChange = { walletName = it; errorText = null },
                                    label = { Text("Wallet Name") },
                                    placeholder = { Text("e.g., Cash, bKash, Main Bank") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("wallet_name_input")
                                )

                                OutlinedTextField(
                                    value = openingBalanceText,
                                    onValueChange = { openingBalanceText = it; errorText = null },
                                    label = { Text("Opening Balance ($currency)") },
                                    placeholder = { Text("0.00") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("wallet_balance_input")
                                )

                                // Wallet Type Pill Selector
                                Text(
                                    text = "Type:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    WalletType.entries.forEach { wt ->
                                        val selected = selectedType == wt
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) financeColors.heroCard else financeColors.cardElevated,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) financeColors.heroCard else financeColors.cardBorder
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { selectedType = wt }
                                        ) {
                                            Text(
                                                text = wt.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                            )
                                        }
                                    }
                                }

                                // Color Swatches
                                Text(
                                    text = "Color:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    WalletSwatches.forEach { swatch ->
                                        val isSelected = selectedColor == swatch
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color(swatch))
                                                .then(
                                                    if (isSelected) Modifier.border(
                                                        3.dp,
                                                        MaterialTheme.colorScheme.onSurface,
                                                        CircleShape
                                                    ) else Modifier
                                                )
                                                .clickable { selectedColor = swatch }
                                        )
                                    }
                                }

                                // Transfer Fee / Charge + Unit Toggle (% | currency)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = feeValueText,
                                        onValueChange = { feeValueText = it; errorText = null },
                                        label = { Text("Transfer Fee / Charge") },
                                        placeholder = { Text("0") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("wallet_fee_input")
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = financeColors.cardElevated,
                                        border = BorderStroke(1.dp, financeColors.cardBorder)
                                    ) {
                                        Row(modifier = Modifier.padding(3.dp)) {
                                            listOf(
                                                FeeType.PERCENT to "%",
                                                FeeType.FIXED to currency
                                            ).forEach { (ft, label) ->
                                                val sel = selectedFeeType == ft
                                                Surface(
                                                    shape = RoundedCornerShape(11.dp),
                                                    color = if (sel) financeColors.heroCard else Color.Transparent,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(11.dp))
                                                        .clickable { selectedFeeType = ft }
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (errorText != null) {
                                    Text(
                                        text = errorText!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                Button(
                                    onClick = {
                                        val balCents = if (openingBalanceText.isBlank()) {
                                            0L
                                        } else {
                                            FinanceFormatters.parseAmountToCents(openingBalanceText)
                                        }
                                        val feeVal = if (feeValueText.isBlank()) {
                                            0.0
                                        } else {
                                            feeValueText.trim().toDoubleOrNull()
                                        }
                                        when {
                                            walletName.isBlank() -> errorText = "Enter a wallet name."
                                            balCents == null -> errorText = "Enter a valid balance."
                                            feeVal == null || feeVal < 0.0 -> errorText = "Enter a valid transfer fee."
                                            else -> {
                                                onSaveWallet(
                                                    editingWalletId,
                                                    walletName.trim(),
                                                    selectedType,
                                                    balCents,
                                                    selectedColor,
                                                    selectedFeeType,
                                                    feeVal
                                                )
                                                resetEditor()
                                                editorExpanded = false
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("save_wallet_button")
                                ) {
                                    Text(
                                        text = if (editingWalletId == 0L) "Save Wallet" else "Update Wallet",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
