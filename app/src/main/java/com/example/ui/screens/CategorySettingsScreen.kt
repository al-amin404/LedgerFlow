package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CategoryEntity
import com.example.data.model.CategoryGroup
import com.example.ui.components.CategoryIconPickerDialog
import com.example.ui.components.CustomColorPickerDialog
import com.example.ui.components.FinanceIcons
import com.example.ui.components.RainbowColorPickerButton
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.WalletSwatches
import com.example.ui.viewmodel.LedgerUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategorySettingsScreen(
    state: LedgerUiState,
    onBack: () -> Unit,
    onOpenWalletSettings: () -> Unit,
    onAddCategory: (name: String, group: CategoryGroup, colorHex: Long, iconKey: String) -> Unit,
    onUpdateCategory: (old: CategoryEntity, name: String, group: CategoryGroup, colorHex: Long, iconKey: String) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    var categoryName by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf(CategoryGroup.EXPENSE) }
    var selectedColor by remember { mutableLongStateOf(WalletSwatches.first()) }
    var selectedIconKey by remember { mutableStateOf("SHOPPING") }

    var showCreateIconPicker by remember { mutableStateOf(false) }
    var showCreateColorPicker by remember { mutableStateOf(false) }

    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var deleteConfirmCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("category_settings_back")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, financeColors.cardBorder, CircleShape)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                    Text(
                        text = "Category Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(
                    onClick = onOpenWalletSettings,
                    modifier = Modifier.testTag("category_to_wallet_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = "Wallet Settings",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Create New Category Card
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
                            Text(
                                text = "Create New Category",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = categoryName,
                                    onValueChange = { categoryName = it; errorText = null },
                                    placeholder = { Text("e.g., Grocery, Rent...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("category_name_input")
                                )

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = financeColors.cardElevated,
                                    border = BorderStroke(1.dp, financeColors.cardBorder),
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { showCreateIconPicker = true }
                                        .testTag("category_icon_picker")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = FinanceIcons.categoryIcon(selectedIconKey),
                                            contentDescription = "Choose Icon",
                                            tint = Color(selectedColor),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CategoryGroup.entries.forEach { group ->
                                    FilterChip(
                                        selected = selectedGroup == group,
                                        onClick = { selectedGroup = group },
                                        label = { Text(group.label) }
                                    )
                                }
                            }

                            Text(
                                text = "Choose Category Color",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            val createColors = remember(selectedColor) {
                                if (WalletSwatches.contains(selectedColor)) WalletSwatches
                                else listOf(selectedColor) + WalletSwatches
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                RainbowColorPickerButton(
                                    isCustomSelected = !WalletSwatches.contains(selectedColor),
                                    onClick = { showCreateColorPicker = true },
                                    modifier = Modifier.testTag("custom_color_picker_button")
                                )
                                createColors.forEach { swatch ->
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

                            if (errorText != null) {
                                Text(
                                    text = errorText!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Tap any category pill below to edit its name, group, icon, or color.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Expense Categories
                item {
                    CategoryGroupSection(
                        title = "Expense Categories (${state.expenseCategories.size})",
                        categories = state.expenseCategories,
                        onCategoryClick = { cat -> editingCategory = cat }
                    )
                }

                // Income Categories
                item {
                    CategoryGroupSection(
                        title = "Income Categories (${state.incomeCategories.size})",
                        categories = state.incomeCategories,
                        onCategoryClick = { cat -> editingCategory = cat }
                    )
                }

                // Savings Categories
                item {
                    CategoryGroupSection(
                        title = "Savings Categories (${state.savingsCategories.size})",
                        categories = state.savingsCategories,
                        onCategoryClick = { cat -> editingCategory = cat }
                    )
                }
            }

            // Bottom pinned full-width coral + Add Category button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = {
                        if (categoryName.isBlank()) {
                            errorText = "Enter a category name first."
                        } else {
                            onAddCategory(categoryName.trim(), selectedGroup, selectedColor, selectedIconKey)
                            categoryName = ""
                            errorText = null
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
                        .testTag("add_category_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Add Category",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showCreateIconPicker) {
        CategoryIconPickerDialog(
            selectedIconKey = selectedIconKey,
            accentColor = Color(selectedColor),
            onDismiss = { showCreateIconPicker = false },
            onSelectIcon = { selectedIconKey = it }
        )
    }

    if (showCreateColorPicker) {
        CustomColorPickerDialog(
            initialColorHex = selectedColor,
            onDismiss = { showCreateColorPicker = false },
            onColorSelected = { chosen ->
                selectedColor = chosen
                showCreateColorPicker = false
            }
        )
    }

    editingCategory?.let { target ->
        EditCategoryDialog(
            category = target,
            onDismiss = { editingCategory = null },
            onSave = { name, group, colorHex, iconKey ->
                onUpdateCategory(target, name, group, colorHex, iconKey)
                editingCategory = null
            },
            onRequestDelete = {
                editingCategory = null
                deleteConfirmCategory = target
            }
        )
    }

    deleteConfirmCategory?.let { cat ->
        AlertDialog(
            onDismissRequest = { deleteConfirmCategory = null },
            title = { Text("Remove Category?") },
            text = { Text("Delete '${cat.name}' from your categories? Existing transactions keep their label.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(cat.id)
                        deleteConfirmCategory = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmCategory = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditCategoryDialog(
    category: CategoryEntity,
    onDismiss: () -> Unit,
    onSave: (name: String, group: CategoryGroup, colorHex: Long, iconKey: String) -> Unit,
    onRequestDelete: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    var name by remember(category.id) { mutableStateOf(category.name) }
    var group by remember(category.id) { mutableStateOf(CategoryGroup.fromRaw(category.groupType)) }
    var colorHex by remember(category.id) { mutableLongStateOf(category.colorHex) }
    var iconKey by remember(category.id) { mutableStateOf(category.iconKey) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val colorOptions = remember(colorHex) {
        if (WalletSwatches.contains(colorHex)) WalletSwatches
        else listOf(colorHex) + WalletSwatches
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Category") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; errorText = null },
                        label = { Text("Category Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_category_name_input")
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = financeColors.cardElevated,
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showIconPicker = true }
                            .testTag("edit_category_icon_picker")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = FinanceIcons.categoryIcon(iconKey),
                                contentDescription = "Choose Icon",
                                tint = Color(colorHex),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CategoryGroup.entries.forEach { g ->
                        FilterChip(
                            selected = group == g,
                            onClick = { group = g },
                            label = { Text(g.label) }
                        )
                    }
                }

                Text(
                    text = "Color",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    RainbowColorPickerButton(
                        isCustomSelected = !WalletSwatches.contains(colorHex),
                        onClick = { showColorPicker = true },
                        modifier = Modifier.testTag("edit_custom_color_button")
                    )
                    colorOptions.forEach { swatch ->
                        val active = colorHex == swatch
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .then(
                                    if (active) Modifier.border(
                                        2.5.dp,
                                        MaterialTheme.colorScheme.onSurface,
                                        CircleShape
                                    ) else Modifier
                                )
                                .clickable { colorHex = swatch }
                        )
                    }
                }

                if (category.isCustom) {
                    OutlinedButton(
                        onClick = onRequestDelete,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Category", color = MaterialTheme.colorScheme.error)
                    }
                }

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
                    if (name.isBlank()) {
                        errorText = "Enter a category name."
                    } else {
                        onSave(name.trim(), group, colorHex, iconKey)
                    }
                },
                modifier = Modifier.testTag("save_edited_category_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showIconPicker) {
        CategoryIconPickerDialog(
            selectedIconKey = iconKey,
            accentColor = Color(colorHex),
            onDismiss = { showIconPicker = false },
            onSelectIcon = { iconKey = it }
        )
    }

    if (showColorPicker) {
        CustomColorPickerDialog(
            initialColorHex = colorHex,
            onDismiss = { showColorPicker = false },
            onColorSelected = { chosen ->
                colorHex = chosen
                showColorPicker = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryGroupSection(
    title: String,
    categories: List<CategoryEntity>,
    onCategoryClick: (CategoryEntity) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { cat ->
                val chipColor = Color(cat.colorHex)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = chipColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, chipColor.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onCategoryClick(cat) }
                        .testTag("category_chip_${cat.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = FinanceIcons.categoryIcon(cat.iconKey),
                            contentDescription = null,
                            tint = chipColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit ${cat.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}
