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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.WalletEntity
import com.example.data.model.FeeType
import com.example.data.model.WalletType
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.WalletSwatches
import com.example.util.FinanceFormatters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletEditorModalSheet(
    initialWallet: WalletEntity?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long,
        name: String,
        type: WalletType,
        balanceCents: Long,
        colorHex: Long,
        feeType: FeeType,
        feeValue: Double
    ) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialWallet != null

    var walletName by remember(initialWallet?.id) { mutableStateOf(initialWallet?.name ?: "") }
    var balanceText by remember(initialWallet?.id) {
        mutableStateOf(
            initialWallet?.let { String.format(Locale.US, "%.2f", it.balanceCents / 100.0) } ?: ""
        )
    }
    var selectedType by remember(initialWallet?.id) {
        mutableStateOf(initialWallet?.let { WalletType.fromRaw(it.type) } ?: WalletType.MFS)
    }
    var selectedColor by remember(initialWallet?.id) {
        mutableLongStateOf(initialWallet?.colorHex ?: WalletSwatches.first())
    }
    var selectedFeeType by remember(initialWallet?.id) {
        mutableStateOf(initialWallet?.let { FeeType.fromRaw(it.feeType) } ?: FeeType.PERCENT)
    }
    var feeValueText by remember(initialWallet?.id) {
        mutableStateOf(
            if (initialWallet != null && initialWallet.feeValue > 0.0) {
                initialWallet.feeValue.toString()
            } else {
                ""
            }
        )
    }
    var showColorPicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val colorOptions = remember(selectedColor) {
        if (WalletSwatches.contains(selectedColor)) WalletSwatches
        else listOf(selectedColor) + WalletSwatches
    }
    val hexLabel = remember(selectedColor) {
        String.format(Locale.US, "#%06X", (selectedColor and 0xFFFFFFL).toInt())
    }
    val previewAccent = Color(selectedColor)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
                .testTag("wallet_editor_modal")
        ) {
            // Modal header with live wallet icon preview
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(previewAccent.copy(alpha = 0.16f))
                            .border(1.5.dp, previewAccent.copy(alpha = 0.45f), CircleShape)
                    ) {
                        Icon(
                            imageVector = FinanceIcons.walletIcon(selectedType),
                            contentDescription = null,
                            tint = previewAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isEditing) "Edit Wallet" else "Add New Wallet",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isEditing) {
                                "Update details, color, or default transfer fee"
                            } else {
                                "Create a Cash, MFS, Bank, or Card wallet"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("wallet_editor_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close wallet editor"
                    )
                }
            }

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
                value = balanceText,
                onValueChange = { balanceText = it; errorText = null },
                label = { Text(if (isEditing) "Current Balance ($currencySymbol)" else "Opening Balance ($currencySymbol)") },
                placeholder = { Text("0.00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_balance_input")
            )

            // Wallet Type Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Wallet Type",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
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
                                .testTag("wallet_type_${wt.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = FinanceIcons.walletIcon(wt),
                                    contentDescription = null,
                                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = wt.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Wallet Color Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Wallet Color",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = previewAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, previewAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showColorPicker = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(previewAccent)
                            )
                            Text(
                                text = "$hexLabel • Custom",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 2.dp)
                ) {
                    RainbowColorPickerButton(
                        isCustomSelected = !WalletSwatches.contains(selectedColor),
                        onClick = { showColorPicker = true },
                        modifier = Modifier.testTag("wallet_color_picker_button")
                    )
                    colorOptions.forEach { swatch ->
                        val isSelected = selectedColor == swatch
                        val swatchColor = Color(swatch)
                        val checkTint = if (swatchColor.luminance() > 0.55f) Color.Black else Color.White
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .then(
                                    if (isSelected) Modifier.border(
                                        2.5.dp,
                                        MaterialTheme.colorScheme.onSurface,
                                        CircleShape
                                    ) else Modifier
                                )
                                .clickable { selectedColor = swatch }
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected color",
                                    tint = checkTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Default Transfer Fee + Unit Toggle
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
                            FeeType.FIXED to currencySymbol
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

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(0.4f)
                        .height(52.dp)
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        val balCents = if (balanceText.isBlank()) {
                            0L
                        } else {
                            FinanceFormatters.parseAmountToCents(balanceText)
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
                                onSave(
                                    initialWallet?.id ?: 0L,
                                    walletName.trim(),
                                    selectedType,
                                    balCents,
                                    selectedColor,
                                    selectedFeeType,
                                    feeVal
                                )
                                onDismiss()
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(0.6f)
                        .height(52.dp)
                        .testTag("save_wallet_button")
                ) {
                    Text(
                        text = if (isEditing) "Update Wallet" else "Save Wallet",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showColorPicker) {
        CustomColorPickerDialog(
            initialColorHex = selectedColor,
            onDismiss = { showColorPicker = false },
            onColorSelected = { chosen ->
                selectedColor = chosen
                showColorPicker = false
            }
        )
    }
}
