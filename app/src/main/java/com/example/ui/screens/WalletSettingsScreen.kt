package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.local.entity.WalletEntity
import com.example.data.model.FeeType
import com.example.data.model.WalletType
import com.example.ui.components.FinanceIcons
import com.example.ui.components.WalletEditorModalSheet
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoFigureSmall
import com.example.ui.viewmodel.LedgerUiState
import com.example.util.FinanceFormatters
import kotlin.math.roundToLong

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
    onReorderWallets: (List<Long>) -> Unit,
    onDeleteWallet: (Long) -> Unit,
    onUnarchiveWallet: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val currency = state.preferences.currencySymbol
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val itemSpacingPx = with(density) { 12.dp.toPx() }

    var showEditorModal by remember { mutableStateOf(false) }
    var editingWallet by remember { mutableStateOf<WalletEntity?>(null) }
    var pendingRemovalWallet by remember { mutableStateOf<WalletEntity?>(null) }
    var isReorderMode by remember { mutableStateOf(false) }
    var showArchivedSection by remember { mutableStateOf(true) }

    // Local list used for smooth drag-and-drop reordering before committing to Room
    var orderedWallets by remember { mutableStateOf(state.wallets) }
    var draggingWalletId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeights = remember { mutableStateMapOf<Long, Int>() }

    LaunchedEffect(state.wallets) {
        if (draggingWalletId == null) {
            orderedWallets = state.wallets
        }
        if (state.wallets.size < 2 && isReorderMode) {
            isReorderMode = false
        }
    }

    fun moveWallet(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        if (fromIndex !in orderedWallets.indices || toIndex !in orderedWallets.indices) return
        val updated = orderedWallets.toMutableList().apply {
            val moved = removeAt(fromIndex)
            add(toIndex, moved)
        }
        orderedWallets = updated
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onReorderWallets(updated.map { it.id })
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Top bar with Back button, title, and + Add modal trigger
            item(key = "header_bar") {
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
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("wallet_settings_back")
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
                            text = "Wallets",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = {
                            editingWallet = null
                            showEditorModal = true
                        },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("add_wallet_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Wallet", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Header Info Card
            item(key = "info_card") {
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
                                text = if (orderedWallets.size >= 2) {
                                    "Drag handles or tap Reorder to set how wallets appear across the app"
                                } else {
                                    "Manage your wallets, custom colors, and default transfer fees"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Active Wallets Section Header + Reorder Toggle
            item(key = "active_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                ) {
                    Text(
                        text = "Active Wallets (${orderedWallets.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (orderedWallets.size >= 2) {
                        Surface(
                            onClick = { isReorderMode = !isReorderMode },
                            shape = RoundedCornerShape(18.dp),
                            color = if (isReorderMode) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isReorderMode) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                } else {
                                    financeColors.cardBorder
                                }
                            ),
                            modifier = Modifier.testTag("wallet_reorder_toggle")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isReorderMode) Icons.Rounded.Check else Icons.Rounded.SwapVert,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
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

            if (orderedWallets.isEmpty()) {
                item(key = "empty_wallets") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = "No active wallets yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Add a Cash, MFS, Bank, or Card wallet to start tracking balances and fees.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            FilledTonalButton(
                                onClick = {
                                    editingWallet = null
                                    showEditorModal = true
                                },
                                modifier = Modifier.testTag("empty_add_wallet_modal_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Wallet")
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(orderedWallets, key = { _, wallet -> wallet.id }) { index, wallet ->
                    val isDragging = draggingWalletId == wallet.id
                    val entryCount = state.walletEntryCounts[wallet.id] ?: 0
                    val canReorder = orderedWallets.size >= 2

                    ActiveWalletRowCard(
                        wallet = wallet,
                        currency = currency,
                        hideBalances = state.effectiveHideBalances,
                        entryCount = entryCount,
                        canReorder = canReorder,
                        isReorderMode = isReorderMode,
                        isDragging = isDragging,
                        dragOffsetY = if (isDragging) dragOffsetY else 0f,
                        canMoveUp = index > 0,
                        canMoveDown = index < orderedWallets.lastIndex,
                        onMoveUp = { moveWallet(index, index - 1) },
                        onMoveDown = { moveWallet(index, index + 1) },
                        onDragStart = {
                            draggingWalletId = wallet.id
                            dragOffsetY = 0f
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onDragDelta = { deltaY ->
                            if (draggingWalletId != wallet.id) return@ActiveWalletRowCard
                            dragOffsetY += deltaY
                            val currentIdx = orderedWallets.indexOfFirst { it.id == wallet.id }
                            if (currentIdx == -1) return@ActiveWalletRowCard
                            val currentHeight = (itemHeights[wallet.id] ?: 180).toFloat() + itemSpacingPx
                            val swapThreshold = currentHeight * 0.52f

                            if (dragOffsetY > swapThreshold && currentIdx < orderedWallets.lastIndex) {
                                val nextList = orderedWallets.toMutableList().apply {
                                    val moved = removeAt(currentIdx)
                                    add(currentIdx + 1, moved)
                                }
                                orderedWallets = nextList
                                dragOffsetY -= currentHeight
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (dragOffsetY < -swapThreshold && currentIdx > 0) {
                                val nextList = orderedWallets.toMutableList().apply {
                                    val moved = removeAt(currentIdx)
                                    add(currentIdx - 1, moved)
                                }
                                orderedWallets = nextList
                                dragOffsetY += currentHeight
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = {
                            if (draggingWalletId == wallet.id) {
                                val newOrder = orderedWallets.map { it.id }
                                draggingWalletId = null
                                dragOffsetY = 0f
                                if (newOrder != state.wallets.map { it.id }) {
                                    onReorderWallets(newOrder)
                                }
                            }
                        },
                        onEdit = {
                            editingWallet = wallet
                            showEditorModal = true
                        },
                        onRequestRemove = { pendingRemovalWallet = wallet },
                        modifier = Modifier
                            .then(if (isDragging) Modifier else Modifier.animateItem())
                            .zIndex(if (isDragging) 2f else 0f)
                            .onSizeChanged { itemHeights[wallet.id] = it.height }
                    )
                }
            }

            // Archived Wallets Section (if any exist)
            if (state.archivedWallets.isNotEmpty()) {
                item(key = "archived_header") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showArchivedSection = !showArchivedSection }
                            .testTag("archived_wallets_header")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Archive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Archived Wallets (${state.archivedWallets.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (showArchivedSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (showArchivedSection) "Collapse archived wallets" else "Expand archived wallets",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item(key = "archived_list") {
                    AnimatedVisibility(visible = showArchivedSection) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.archivedWallets.forEach { wallet ->
                                val entryCount = state.walletEntryCounts[wallet.id] ?: 0
                                ArchivedWalletRowCard(
                                    wallet = wallet,
                                    currency = currency,
                                    hideBalances = state.effectiveHideBalances,
                                    entryCount = entryCount,
                                    onRestore = { onUnarchiveWallet(wallet.id) },
                                    onRequestDelete = if (entryCount == 0) {
                                        { pendingRemovalWallet = wallet }
                                    } else {
                                        null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorModal) {
        WalletEditorModalSheet(
            initialWallet = editingWallet,
            currencySymbol = currency,
            onDismiss = {
                showEditorModal = false
                editingWallet = null
            },
            onSave = onSaveWallet
        )
    }

    pendingRemovalWallet?.let { wallet ->
        val entryCount = state.walletEntryCounts[wallet.id] ?: 0
        val willArchive = entryCount > 0 && !wallet.isArchived
        val entryWord = if (entryCount == 1) "entry" else "entries"

        AlertDialog(
            onDismissRequest = { pendingRemovalWallet = null },
            icon = {
                Icon(
                    imageVector = if (willArchive) Icons.Rounded.Archive else Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = if (willArchive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = if (willArchive) "Archive '${wallet.name}'?" else "Delete '${wallet.name}'?"
                )
            },
            text = {
                Text(
                    text = if (willArchive) {
                        "This wallet has $entryCount linked $entryWord. To keep your history and reports intact, it will be archived instead of deleted.\n\nIt will be hidden from active wallets and net worth, and you can restore it anytime from Archived Wallets."
                    } else {
                        "This wallet has no linked entries and will be permanently deleted. This action cannot be undone."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteWallet(wallet.id)
                        pendingRemovalWallet = null
                    },
                    colors = if (willArchive) {
                        ButtonDefaults.buttonColors()
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    },
                    modifier = Modifier.testTag(
                        if (willArchive) "confirm_archive_wallet_button" else "confirm_delete_wallet_button"
                    )
                ) {
                    Text(if (willArchive) "Archive Wallet" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemovalWallet = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ActiveWalletRowCard(
    wallet: WalletEntity,
    currency: String,
    hideBalances: Boolean,
    entryCount: Int,
    canReorder: Boolean,
    isReorderMode: Boolean,
    isDragging: Boolean,
    dragOffsetY: Float,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onEdit: () -> Unit,
    onRequestRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragDelta by rememberUpdatedState(onDragDelta)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val walletType = WalletType.fromRaw(wallet.type)
    val accent = Color(wallet.colorHex)
    val feeType = FeeType.fromRaw(wallet.feeType)
    val feeSummary = when {
        wallet.feeValue <= 0.0 -> null
        feeType == FeeType.PERCENT -> "Fee: ${wallet.feeValue}%"
        else -> "Fee: ${FinanceFormatters.formatCents((wallet.feeValue * 100.0).roundToLong(), currency)}"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isDragging) 6.dp else 0.dp,
        shadowElevation = if (isDragging) 8.dp else 0.dp,
        border = BorderStroke(
            width = if (isDragging) 1.5.dp else 1.dp,
            color = if (isDragging) MaterialTheme.colorScheme.primary else financeColors.cardBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = dragOffsetY
                val scale = if (isDragging) 1.02f else 1f
                scaleX = scale
                scaleY = scale
            }
            .testTag("wallet_card_${wallet.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (canReorder) 2.dp else 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)
        ) {
            if (canReorder) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .pointerInput(wallet.id) {
                            detectVerticalDragGestures(
                                onDragStart = { currentOnDragStart() },
                                onDragEnd = { currentOnDragEnd() },
                                onDragCancel = { currentOnDragEnd() },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    currentOnDragDelta(dragAmount)
                                }
                            )
                        }
                        .testTag("wallet_drag_handle_${wallet.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = "Drag to reorder ${wallet.name}",
                        tint = if (isDragging || isReorderMode) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            }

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
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = walletType.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Balance: ${FinanceFormatters.formatBalanceCents(wallet.balanceCents, currency, hideBalances)}",
                    style = MonoFigureSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaParts = buildList {
                    if (feeSummary != null) add(feeSummary)
                    if (entryCount > 0) {
                        add("$entryCount ${if (entryCount == 1) "entry" else "entries"}")
                    }
                }
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (feeSummary != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isReorderMode) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = canMoveUp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("wallet_move_up_${wallet.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Move ${wallet.name} up"
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = canMoveDown,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("wallet_move_down_${wallet.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Move ${wallet.name} down"
                    )
                }
            } else {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("wallet_edit_${wallet.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit ${wallet.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onRequestRemove,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("wallet_delete_${wallet.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = if (entryCount > 0) "Archive ${wallet.name}" else "Delete ${wallet.name}",
                        tint = financeColors.expense,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchivedWalletRowCard(
    wallet: WalletEntity,
    currency: String,
    hideBalances: Boolean,
    entryCount: Int,
    onRestore: () -> Unit,
    onRequestDelete: (() -> Unit)?
) {
    val financeColors = LocalFinanceColors.current
    val walletType = WalletType.fromRaw(wallet.type)
    val accent = Color(wallet.colorHex)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("archived_wallet_card_${wallet.id}")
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
                    .size(40.dp)
                    .alpha(0.65f)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.28f), CircleShape)
            ) {
                Icon(
                    imageVector = FinanceIcons.walletIcon(walletType),
                    contentDescription = walletType.label,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = wallet.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "Archived",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                val entryLabel = "$entryCount ${if (entryCount == 1) "entry" else "entries"}"
                Text(
                    text = "${FinanceFormatters.formatBalanceCents(wallet.balanceCents, currency, hideBalances)} • $entryLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onRestore,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("wallet_unarchive_${wallet.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Unarchive,
                    contentDescription = "Restore ${wallet.name}",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (onRequestDelete != null) {
                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("archived_wallet_delete_${wallet.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete archived ${wallet.name}",
                        tint = financeColors.expense,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
