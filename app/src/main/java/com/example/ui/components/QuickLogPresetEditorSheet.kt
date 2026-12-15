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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.QuickLogPresetEntity
import com.example.data.model.TransactionType
import com.example.ui.theme.LocalFinanceColors
import com.example.util.FinanceFormatters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickLogPresetEditorSheet(
    initialPreset: QuickLogPresetEntity?,
    expenseCategories: List<CategoryEntity>,
    incomeCategories: List<CategoryEntity>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long,
        title: String,
        category: String,
        type: TransactionType,
        amountCents: Long,
        note: String
    ) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialPreset != null

    val initialType = remember(initialPreset?.id) {
        val parsed = initialPreset?.let { TransactionType.fromRaw(it.type) } ?: TransactionType.EXPENSE
        if (parsed == TransactionType.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
    }
    var selectedType by remember(initialPreset?.id) { mutableStateOf(initialType) }
    var title by remember(initialPreset?.id) { mutableStateOf(initialPreset?.title ?: "") }
    var priceText by remember(initialPreset?.id) {
        mutableStateOf(
            initialPreset?.let { preset ->
                val whole = preset.amountCents % 100L == 0L
                if (whole) (preset.amountCents / 100L).toString()
                else String.format(Locale.US, "%.2f", preset.amountCents / 100.0)
            } ?: ""
        )
    }
    val availableCategories = remember(selectedType, expenseCategories, incomeCategories) {
        if (selectedType == TransactionType.INCOME) incomeCategories else expenseCategories
    }
    var selectedCategory by remember(initialPreset?.id) {
        mutableStateOf(
            initialPreset?.category?.takeIf { it.isNotBlank() }
                ?: (if (initialType == TransactionType.INCOME) incomeCategories else expenseCategories)
                    .firstOrNull()?.name
                ?: if (initialType == TransactionType.INCOME) "Salary" else "Food"
        )
    }
    var note by remember(initialPreset?.id) { mutableStateOf(initialPreset?.note ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val allKnownCategories = remember(expenseCategories, incomeCategories) {
        expenseCategories + incomeCategories
    }
    val matchedCategory = remember(selectedCategory, allKnownCategories) {
        allKnownCategories.firstOrNull { it.name.equals(selectedCategory, ignoreCase = true) }
    }
    val typeAccent = if (selectedType == TransactionType.INCOME) financeColors.income else financeColors.expense
    val badgeAccent = matchedCategory?.let { Color(it.colorHex) } ?: typeAccent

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
                .testTag("quick_log_editor_modal")
        ) {
            // Header with live category badge preview
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(badgeAccent.copy(alpha = 0.16f))
                            .border(1.5.dp, badgeAccent.copy(alpha = 0.45f), CircleShape)
                    ) {
                        Icon(
                            imageVector = FinanceIcons.resolveCategoryIcon(selectedCategory, allKnownCategories),
                            contentDescription = null,
                            tint = badgeAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isEditing) "Edit Quick Log Item" else "New Quick Log Item",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isEditing) {
                                "Update item name, price, or category"
                            } else {
                                "Create a 1-tap preset for fast logging"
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
                        .testTag("quick_log_editor_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close editor"
                    )
                }
            }

            // Transaction Type Selector (Expense / Income)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(
                    Triple(TransactionType.EXPENSE, "Expense", Icons.Rounded.ArrowUpward),
                    Triple(TransactionType.INCOME, "Income", Icons.Rounded.ArrowDownward)
                ).forEach { (typeOption, label, icon) ->
                    val selected = selectedType == typeOption
                    val accent = if (typeOption == TransactionType.INCOME) financeColors.income else financeColors.expense
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) accent.copy(alpha = 0.14f) else financeColors.cardElevated,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) accent else financeColors.cardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (selectedType != typeOption) {
                                    selectedType = typeOption
                                    val targetList = if (typeOption == TransactionType.INCOME) {
                                        incomeCategories
                                    } else {
                                        expenseCategories
                                    }
                                    if (targetList.none { it.name.equals(selectedCategory, ignoreCase = true) }) {
                                        selectedCategory = targetList.firstOrNull()?.name
                                            ?: if (typeOption == TransactionType.INCOME) "Salary" else "Food"
                                    }
                                }
                            }
                            .testTag("quick_log_type_${typeOption.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Item Name
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorText = null
                },
                label = { Text("Item name") },
                placeholder = { Text("e.g. Morning Coffee, Bus Fare") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_log_title_input")
            )

            // Price / Amount
            OutlinedTextField(
                value = priceText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                    if (filtered.count { it == '.' } <= 1) {
                        priceText = filtered
                        errorText = null
                    }
                },
                label = { Text("Default price") },
                placeholder = { Text("0.00") },
                prefix = {
                    Text(
                        text = "$currencySymbol ",
                        fontWeight = FontWeight.Bold,
                        color = typeAccent
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_log_price_input")
            )

            // Category picker chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "CATEGORY",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val chipCategories = remember(availableCategories, selectedCategory) {
                    val hasSelected = availableCategories.any { it.name.equals(selectedCategory, ignoreCase = true) }
                    if (hasSelected || selectedCategory.isBlank()) {
                        availableCategories
                    } else {
                        listOf(
                            CategoryEntity(
                                id = -1L,
                                name = selectedCategory,
                                groupType = selectedType.name,
                                colorHex = if (selectedType == TransactionType.INCOME) 0xFF10B981 else 0xFFF59E0B,
                                iconKey = "OTHER"
                            )
                        ) + availableCategories
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    chipCategories.forEach { cat ->
                        val isSelected = cat.name.equals(selectedCategory, ignoreCase = true)
                        val catColor = Color(cat.colorHex)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) catColor.copy(alpha = 0.18f) else financeColors.cardElevated,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) catColor else financeColors.cardBorder
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedCategory = cat.name
                                    errorText = null
                                }
                                .testTag("quick_log_category_${cat.name}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = FinanceIcons.categoryIcon(cat.iconKey),
                                    contentDescription = null,
                                    tint = catColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Optional Default Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                placeholder = { Text("Defaults to item name if left blank") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_log_note_input")
            )

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Actions
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_log_editor_cancel_button")
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val trimmedTitle = title.trim()
                        val amountCents = FinanceFormatters.parseAmountToCents(priceText)
                        when {
                            trimmedTitle.isBlank() -> errorText = "Please enter an item name."
                            amountCents == null || amountCents <= 0L -> errorText = "Please enter a valid price greater than 0."
                            selectedCategory.isBlank() -> errorText = "Please choose a category."
                            else -> {
                                onSave(
                                    initialPreset?.id ?: 0L,
                                    trimmedTitle,
                                    selectedCategory,
                                    selectedType,
                                    amountCents,
                                    note.trim().ifBlank { trimmedTitle }
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_log_editor_save_button")
                ) {
                    Text(if (isEditing) "Save Changes" else "Add Item")
                }
            }
        }
    }
}
