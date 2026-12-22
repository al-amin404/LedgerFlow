package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.entity.WalletEntity
import com.example.data.model.WalletType
import com.example.ui.components.DailyCumulativeLineChart
import com.example.ui.components.FinanceIcons
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoFigureLarge
import com.example.ui.theme.MonoFigureMedium
import com.example.ui.theme.MonoFigureSmall
import com.example.ui.viewmodel.LedgerUiState
import com.example.util.FinanceFormatters
import java.util.Calendar

@Composable
fun OverviewScreen(
    state: LedgerUiState,
    onOpenSettings: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenWalletSettings: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenLoans: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenCategorySettings: () -> Unit,
    onEditUserName: () -> Unit,
    onToggleBalanceVisibility: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val currency = state.preferences.currencySymbol
    val hideBalances = state.effectiveHideBalances
    val pagerState = rememberPagerState(pageCount = { 2 })
    var trendMode by remember { mutableIntStateOf(0) } // 0 = Week, 1 = Month

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Top Brand Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_ledgerflow_mark_1796240438494),
                            contentDescription = "HisabBee mark",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Text(
                            text = "HisabBee",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val isDriveConnected = state.preferences.connectedDriveEmail != null
                        val hasConflict = state.pendingSyncConflict != null
                        val hasPending = state.preferences.hasPendingLocalChanges

                        Surface(
                            onClick = onSyncNow,
                            enabled = !state.isDriveBusy,
                            shape = RoundedCornerShape(20.dp),
                            color = when {
                                hasConflict -> financeColors.expense.copy(alpha = 0.14f)
                                isDriveConnected -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    hasConflict -> financeColors.expense.copy(alpha = 0.5f)
                                    isDriveConnected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                    else -> financeColors.cardBorder
                                }
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("header_sync_now_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                if (state.isDriveBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = null,
                                        tint = if (hasConflict) financeColors.expense else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = when {
                                        state.isDriveBusy -> "Syncing"
                                        hasConflict -> "Conflict"
                                        else -> "Sync Now"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (hasConflict) financeColors.expense else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("header_sync_button")
                        ) {
                            Box {
                                Icon(
                                    imageVector = if (state.preferences.biometricLockEnabled && !isDriveConnected) {
                                        Icons.Rounded.Lock
                                    } else if (isDriveConnected) {
                                        Icons.Rounded.CloudDone
                                    } else {
                                        Icons.Rounded.CloudOff
                                    },
                                    contentDescription = "Cloud sync status",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                hasConflict -> financeColors.expense
                                                isDriveConnected && hasPending -> financeColors.warning
                                                isDriveConnected -> financeColors.income
                                                else -> MaterialTheme.colorScheme.primary
                                            }
                                        )
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("header_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Open Settings",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Swipeable Dark Balance Hero Card
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth()
                    ) { page ->
                        when (page) {
                            0 -> BalanceHeroCard(
                                state = state,
                                currency = currency,
                                hideBalances = hideBalances,
                                heroColor = financeColors.heroCard,
                                incomeColor = financeColors.income,
                                expenseColor = financeColors.expense,
                                onEditUserName = onEditUserName,
                                onToggleBalanceVisibility = onToggleBalanceVisibility
                            )
                            else -> VaultSummaryHeroCard(
                                state = state,
                                currency = currency,
                                hideBalances = hideBalances,
                                heroColor = financeColors.heroCard,
                                incomeColor = financeColors.income,
                                expenseColor = financeColors.expense,
                                onOpenLoans = onOpenLoans,
                                onToggleBalanceVisibility = onToggleBalanceVisibility
                            )
                        }
                    }

                    // Pager Dots
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(2) { idx ->
                            val active = pagerState.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .height(7.dp)
                                    .width(if (active) 18.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline
                                    )
                            )
                        }
                    }
                }
            }

            // My Wallets Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "My Wallets",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = onOpenWalletSettings,
                            modifier = Modifier.testTag("manage_wallets_button")
                        ) {
                            Text("Manage")
                        }
                    }

                    if (state.wallets.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, financeColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("No wallets yet", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "Add Cash, MFS, or Bank accounts",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Button(
                                    onClick = onOpenWalletSettings,
                                    modifier = Modifier.testTag("empty_create_wallet_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add")
                                }
                            }
                        }
                    } else if (state.wallets.size <= 2) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            state.wallets.forEach { wallet ->
                                DarkWalletMiniCard(
                                    wallet = wallet,
                                    currency = currency,
                                    hideBalances = hideBalances,
                                    cardColor = financeColors.heroCard,
                                    onClick = onOpenWalletSettings,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.wallets, key = { it.id }) { wallet ->
                                DarkWalletMiniCard(
                                    wallet = wallet,
                                    currency = currency,
                                    hideBalances = hideBalances,
                                    cardColor = financeColors.heroCard,
                                    onClick = onOpenWalletSettings,
                                    modifier = Modifier.width(172.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3-Tile Quick Tools Row (Functional shortcuts, no unrequested AI features)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Quick Tools",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Local & Drive",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QuickToolTile(
                            label = "Goals",
                            icon = Icons.Rounded.Flag,
                            onClick = onOpenGoals,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tool_goals")
                        )
                        QuickToolTile(
                            label = "Budgets",
                            icon = Icons.Rounded.PieChart,
                            onClick = onOpenInsights,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tool_budgets")
                        )
                        QuickToolTile(
                            label = "Categories",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            onClick = onOpenCategorySettings,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tool_categories")
                        )
                        QuickToolTile(
                            label = "Export",
                            icon = Icons.Rounded.FileDownload,
                            onClick = onOpenInsights,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tool_export")
                        )
                    }
                }
            }

            // Daily Spend Trend Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = "Daily Spend Trend",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                val trendTotal = if (trendMode == 0) state.weeklySpendTotalCents else state.monthlyExpenseCents
                                Text(
                                    text = "Total: ${FinanceFormatters.formatCents(trendTotal, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(modifier = Modifier.padding(3.dp)) {
                                    listOf("Week", "Month").forEachIndexed { idx, label ->
                                        val selected = trendMode == idx
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (selected) financeColors.heroCard else Color.Transparent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { trendMode = idx }
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        DailyCumulativeLineChart(
                            points = if (trendMode == 0) state.weeklyDailySpend else state.dailyCumulativeSpend,
                            totalBudgetLimitCents = if (trendMode == 0) 0L else state.totalBudgetLimitCents,
                            currencySymbol = currency
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceHeroCard(
    state: LedgerUiState,
    currency: String,
    hideBalances: Boolean,
    heroColor: Color,
    incomeColor: Color,
    expenseColor: Color,
    onEditUserName: () -> Unit,
    onToggleBalanceVisibility: () -> Unit
) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val isDay = hour in 6..17

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = heroColor),
        modifier = Modifier
            .fillMaxWidth()
            .height(196.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.04f),
                    radius = size.height * 0.65f,
                    center = Offset(size.width * 0.85f, size.height * 0.72f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.03f),
                    radius = size.height * 0.45f,
                    center = Offset(size.width * 0.65f, size.height * 0.9f)
                )
            }

            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Total Balance",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = onToggleBalanceVisibility,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_hide_balance_button")
                        ) {
                            Icon(
                                imageVector = if (hideBalances) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (hideBalances) "Show balances" else "Hide balances",
                                tint = Color.White.copy(alpha = 0.82f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onEditUserName)
                            .padding(2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = FinanceFormatters.greetingForHour(hour),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = state.preferences.userName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit display name",
                                tint = Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                Text(
                    text = FinanceFormatters.formatBalanceCents(
                        cents = state.totalNetWorthCents,
                        currencySymbol = currency,
                        hideBalance = hideBalances
                    ),
                    style = MonoFigureLarge.copy(fontSize = 30.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("home_total_balance_text")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Income",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = FinanceFormatters.formatBalanceCents(
                                cents = state.monthlyIncomeCents,
                                currencySymbol = currency,
                                hideBalance = hideBalances
                            ),
                            style = MonoFigureSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = incomeColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Expense",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = FinanceFormatters.formatBalanceCents(
                                cents = state.monthlyExpenseCents,
                                currencySymbol = currency,
                                hideBalance = hideBalances
                            ),
                            style = MonoFigureSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = expenseColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultSummaryHeroCard(
    state: LedgerUiState,
    currency: String,
    hideBalances: Boolean,
    heroColor: Color,
    incomeColor: Color,
    expenseColor: Color,
    onOpenLoans: () -> Unit,
    onToggleBalanceVisibility: () -> Unit
) {
    val totalSavings = state.savingsGoals.sumOf { it.savedCents }
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = heroColor),
        modifier = Modifier
            .fillMaxWidth()
            .height(196.dp)
            .clickable(onClick = onOpenLoans)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.04f),
                    radius = size.height * 0.65f,
                    center = Offset(size.width * 0.85f, size.height * 0.72f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.03f),
                    radius = size.height * 0.45f,
                    center = Offset(size.width * 0.65f, size.height * 0.9f)
                )
            }

            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Savings & Loans Vault",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = onToggleBalanceVisibility,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("vault_toggle_hide_balance_button")
                        ) {
                            Icon(
                                imageVector = if (hideBalances) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (hideBalances) "Show balances" else "Hide balances",
                                tint = Color.White.copy(alpha = 0.82f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Vault Overview",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.Handshake,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = "Tap to open",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1
                        )
                    }
                }

                Text(
                    text = FinanceFormatters.formatBalanceCents(
                        cents = totalSavings,
                        currencySymbol = currency,
                        hideBalance = hideBalances
                    ),
                    style = MonoFigureLarge.copy(fontSize = 30.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Receivable",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = FinanceFormatters.formatBalanceCents(
                                cents = state.totalReceivableCents,
                                currencySymbol = currency,
                                hideBalance = hideBalances
                            ),
                            style = MonoFigureSmall,
                            color = incomeColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Payable",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = FinanceFormatters.formatBalanceCents(
                                cents = state.totalPayableCents,
                                currencySymbol = currency,
                                hideBalance = hideBalances
                            ),
                            style = MonoFigureSmall,
                            color = expenseColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DarkWalletMiniCard(
    wallet: WalletEntity,
    currency: String,
    hideBalances: Boolean,
    cardColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val walletType = WalletType.fromRaw(wallet.type)
    val accent = Color(wallet.colorHex)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardColor,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.22f))
            ) {
                Icon(
                    imageVector = FinanceIcons.walletIcon(walletType),
                    contentDescription = walletType.label,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = wallet.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = FinanceFormatters.formatBalanceCents(
                        cents = wallet.balanceCents,
                        currencySymbol = currency,
                        hideBalance = hideBalances
                    ),
                    style = MonoFigureSmall,
                    color = if (!hideBalances && wallet.balanceCents < 0) MaterialTheme.colorScheme.error else Color.White.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickToolTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = financeColors.cardElevated,
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
