package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.model.TransactionType
import com.example.ui.components.FinanceIcons
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoFigureLarge
import com.example.ui.theme.MonoFigureSmall
import com.example.util.FinanceFormatters

@Composable
fun TransactionDetailsScreen(
    tx: TransactionEntity?,
    wallets: List<WalletEntity>,
    categories: List<CategoryEntity> = emptyList(),
    currencySymbol: String,
    onBack: () -> Unit,
    onDelete: (TransactionEntity) -> Unit,
    onEdit: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val walletMap = remember(wallets) { wallets.associateBy { it.id } }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top bar: Back circle | Details | Delete circle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("details_back_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, financeColors.cardBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }

                Text(
                    text = "Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (tx != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("details_delete_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(financeColors.expense.copy(alpha = 0.14f))
                                .border(1.dp, financeColors.expense.copy(alpha = 0.25f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete transaction",
                                tint = financeColors.expense
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            if (tx == null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    Text(
                        text = "Transaction no longer exists.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                return@Column
            }

            val txType = TransactionType.fromRaw(tx.type)
            val accent = when (txType) {
                TransactionType.INCOME -> financeColors.income
                TransactionType.EXPENSE -> financeColors.expense
                TransactionType.TRANSFER -> financeColors.transfer
            }
            val topIcon = if (txType == TransactionType.TRANSFER) {
                Icons.AutoMirrored.Rounded.CompareArrows
            } else {
                FinanceIcons.resolveCategoryIcon(tx.category, categories)
            }
            val fromWallet = walletMap[tx.walletId]
            val fromWalletName = when {
                fromWallet == null -> "Wallet #${tx.walletId}"
                fromWallet.isArchived -> "${fromWallet.name} (Archived)"
                else -> fromWallet.name
            }
            val toWalletName = tx.destinationWalletId?.let { destId ->
                val dest = walletMap[destId]
                when {
                    dest == null -> "Wallet #$destId"
                    dest.isArchived -> "${dest.name} (Archived)"
                    else -> dest.name
                }
            }
            val pageBg = MaterialTheme.colorScheme.background
            val ticketSurfaceColor = MaterialTheme.colorScheme.surface

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(26.dp))

                // Ticket receipt card with overlapping top badge
                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = ticketSurfaceColor,
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 30.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 42.dp, bottom = 22.dp)
                        ) {
                            Text(
                                text = if (txType == TransactionType.TRANSFER) "Transfer" else tx.category,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = FinanceFormatters.formatFullTicketDate(tx.timestampMillis),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(18.dp))

                            val prefix = when (txType) {
                                TransactionType.INCOME -> "+ "
                                TransactionType.EXPENSE -> "- "
                                TransactionType.TRANSFER -> "⇄ "
                            }
                            Text(
                                text = "$prefix${FinanceFormatters.formatCents(tx.amountCents, currencySymbol, spaceAfterSymbol = false)}",
                                style = MonoFigureLarge.copy(fontSize = 32.sp),
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )

                            Spacer(modifier = Modifier.height(22.dp))

                            // Ticket semicircular side notches + dashed line
                            val dividerColor = MaterialTheme.colorScheme.outline
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp)
                            ) {
                                val notchRadius = 11.dp.toPx()
                                val centerY = size.height / 2f
                                drawLine(
                                    color = dividerColor,
                                    start = Offset(notchRadius + 6.dp.toPx(), centerY),
                                    end = Offset(size.width - notchRadius - 6.dp.toPx(), centerY),
                                    strokeWidth = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                )
                                drawCircle(
                                    color = pageBg,
                                    radius = notchRadius,
                                    center = Offset(0f, centerY)
                                )
                                drawCircle(
                                    color = pageBg,
                                    radius = notchRadius,
                                    center = Offset(size.width, centerY)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                TicketDetailRow(
                                    icon = Icons.Rounded.NorthEast,
                                    iconTint = accent,
                                    label = if (txType == TransactionType.TRANSFER) "FROM WALLET" else "WALLET",
                                    value = fromWalletName
                                )
                                if (toWalletName != null) {
                                    TicketDetailRow(
                                        icon = Icons.Rounded.SouthWest,
                                        iconTint = accent,
                                        label = "TO WALLET",
                                        value = toWalletName
                                    )
                                }
                                if (tx.feeCents > 0L) {
                                    TicketDetailRow(
                                        icon = Icons.Rounded.ReceiptLong,
                                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        label = "TRANSFER FEE",
                                        value = FinanceFormatters.formatCents(tx.feeCents, currencySymbol)
                                    )
                                }
                                TicketDetailRow(
                                    icon = Icons.Rounded.Category,
                                    iconTint = accent,
                                    label = "CATEGORY",
                                    value = tx.category
                                )
                                if (tx.note.isNotBlank()) {
                                    TicketDetailRow(
                                        icon = Icons.Rounded.Notes,
                                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        label = "NOTE",
                                        value = tx.note
                                    )
                                }
                            }
                        }
                    }

                    // Overlapping top square icon badge
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset(y = 0.dp)
                            .size(62.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(financeColors.transferBg)
                            .border(2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    ) {
                        Icon(
                            imageVector = topIcon,
                            contentDescription = txType.label,
                            tint = accent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom black/dark pill Edit Transaction button
            Button(
                onClick = { onEdit(tx) },
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = financeColors.heroCard,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("details_edit_button")
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Edit Transaction",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showDeleteConfirm && tx != null) {
        val txType = TransactionType.fromRaw(tx.type)
        val label = if (txType == TransactionType.TRANSFER) "Transfer" else tx.category
        val amountFormatted = FinanceFormatters.formatCents(tx.amountCents, currencySymbol)
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Delete Entry?") },
            text = {
                Text(
                    text = "Delete this $label entry of $amountFormatted? The linked wallet balance will be reversed automatically. This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(tx)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_tx_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun TicketDetailRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String
) {
    val financeColors = LocalFinanceColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = financeColors.cardElevated,
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                style = MonoFigureSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
