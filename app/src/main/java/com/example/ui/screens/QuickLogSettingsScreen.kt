package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.QuickLogPresetEntity
import com.example.data.model.TransactionType
import com.example.ui.components.FinanceIcons
import com.example.ui.components.QuickLogPresetEditorSheet
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoFigureSmall
import com.example.ui.viewmodel.LedgerUiState
import com.example.util.FinanceFormatters

@Composable
fun QuickLogSettingsScreen(
    state: LedgerUiState,
    onBack: () -> Unit,
    onSavePreset: (
        existingId: Long,
        title: String,
        category: String,
        type: TransactionType,
        amountCents: Long,
        note: String
    ) -> Unit,
    onDeletePreset: (Long) -> Unit,
    onReorderPresets: (List<Long>) -> Unit,
    onRestoreDefaults: () -> Unit,
    onToggleShowRecent: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val currency = state.preferences.currencySymbol
    val presets = state.quickLogPresets

    var showEditorSheet by remember { mutableStateOf(false) }
    var editingPreset by remember { mutableStateOf<QuickLogPresetEntity?>(null) }
    var pendingDeletePreset by remember { mutableStateOf<QuickLogPresetEntity?>(null) }
    var isReorderMode by remember { mutableStateOf(false) }

    val canReorder = presets.size >= 2
    if (!canReorder && isReorderMode) {
        isReorderMode = false
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Top bar: Back button, Title, Add Item button
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, financeColors.cardBorder, CircleShape)
                            .testTag("quick_log_settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quick Log Items",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Customize 1-tap presets & default prices",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            editingPreset = null
                            showEditorSheet = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_quick_log_item_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Recent entries toggle card
            item {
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
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(financeColors.warning.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = financeColors.warning,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Show recent entries",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Also list up to 3 recent transactions below your saved items",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = state.preferences.showRecentInQuickLog,
                            onCheckedChange = onToggleShowRecent,
                            modifier = Modifier.testTag("quick_log_include_recent_toggle")
                        )
                    }
                }
            }

            // Section header with Reorder toggle
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Text(
                        text = "Saved Items (${presets.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (canReorder) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isReorderMode) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isReorderMode) MaterialTheme.colorScheme.primary else financeColors.cardBorder
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { isReorderMode = !isReorderMode }
                                .testTag("quick_log_reorder_toggle")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isReorderMode) Icons.Rounded.Check else Icons.Rounded.SwapVert,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isReorderMode) "Done" else "Reorder",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (presets.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(financeColors.warning.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = financeColors.warning,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = "No Quick Log items yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Add your frequent expenses or income with preset prices for instant 1-tap logging.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FilledTonalButton(
                                    onClick = onRestoreDefaults,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("restore_default_quick_log_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Load Defaults", maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        editingPreset = null
                                        showEditorSheet = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("empty_add_quick_log_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Item", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = presets,
                    key = { _, item -> item.id }
                ) { index, preset ->
                    QuickLogPresetRowCard(
                        preset = preset,
                        categories = state.categories,
                        currency = currency,
                        isReorderMode = isReorderMode,
                        canMoveUp = index > 0,
                        canMoveDown = index < presets.lastIndex,
                        onMoveUp = {
                            if (index > 0) {
                                val ids = presets.map { it.id }.toMutableList()
                                val moved = ids.removeAt(index)
                                ids.add(index - 1, moved)
                                onReorderPresets(ids)
                            }
                        },
                        onMoveDown = {
                            if (index < presets.lastIndex) {
                                val ids = presets.map { it.id }.toMutableList()
                                val moved = ids.removeAt(index)
                                ids.add(index + 1, moved)
                                onReorderPresets(ids)
                            }
                        },
                        onEdit = {
                            editingPreset = preset
                            showEditorSheet = true
                        },
                        onRequestDelete = {
                            pendingDeletePreset = preset
                        },
                        modifier = Modifier.animateItem()
                    )
                }

                item {
                    Text(
                        text = "Tip: Tap any item to quickly change its default price, name, or category. Changes sync automatically when Google Drive sync is enabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    if (showEditorSheet) {
        QuickLogPresetEditorSheet(
            initialPreset = editingPreset,
            expenseCategories = state.expenseCategories,
            incomeCategories = state.incomeCategories,
            currencySymbol = currency,
            onDismiss = {
                showEditorSheet = false
                editingPreset = null
            },
            onSave = { existingId, title, category, type, amountCents, note ->
                onSavePreset(existingId, title, category, type, amountCents, note)
                showEditorSheet = false
                editingPreset = null
            }
        )
    }

    val targetDelete = pendingDeletePreset
    if (targetDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDeletePreset = null },
            title = { Text("Delete Quick Log Item?") },
            text = {
                Text(
                    "Remove \"${targetDelete.title}\" (${FinanceFormatters.formatCents(targetDelete.amountCents, currency)}) from Quick Log? Existing transactions already logged will not be affected."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePreset(targetDelete.id)
                        pendingDeletePreset = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_quick_log_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePreset = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun QuickLogPresetRowCard(
    preset: QuickLogPresetEntity,
    categories: List<CategoryEntity>,
    currency: String,
    isReorderMode: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val txType = TransactionType.fromRaw(preset.type)
    val typeAccent = if (txType == TransactionType.INCOME) financeColors.income else financeColors.expense
    val matchedCat = remember(preset.category, categories) {
        categories.firstOrNull { it.name.equals(preset.category, ignoreCase = true) }
    }
    val iconAccent = matchedCat?.let { Color(it.colorHex) } ?: typeAccent
    val showNoteHint = preset.note.isNotBlank() && !preset.note.equals(preset.title, ignoreCase = true)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = !isReorderMode, onClick = onEdit)
            .testTag("quick_log_item_card_${preset.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconAccent.copy(alpha = 0.14f))
                    .border(1.dp, iconAccent.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            ) {
                Icon(
                    imageVector = FinanceIcons.resolveCategoryIcon(preset.category, categories),
                    contentDescription = preset.category,
                    tint = iconAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(txType.label)
                        append(" • ")
                        append(preset.category)
                        if (showNoteHint) {
                            append(" • ")
                            append(preset.note)
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = typeAccent.copy(alpha = 0.11f)
                ) {
                    Text(
                        text = FinanceFormatters.formatCents(preset.amountCents, currency),
                        style = MonoFigureSmall,
                        fontWeight = FontWeight.Bold,
                        color = typeAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            if (isReorderMode) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = canMoveUp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("move_up_quick_log_${preset.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Move ${preset.title} up"
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = canMoveDown,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("move_down_quick_log_${preset.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Move ${preset.title} down"
                    )
                }
            } else {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_quick_log_${preset.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit ${preset.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_quick_log_${preset.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${preset.title}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
