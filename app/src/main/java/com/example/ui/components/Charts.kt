package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChartSwatches
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoFigureMedium
import com.example.ui.theme.MonoFigureSmall
import com.example.ui.viewmodel.CategorySpend
import com.example.ui.viewmodel.DailySpendPoint
import com.example.ui.viewmodel.MonthlyCashflow
import com.example.util.FinanceFormatters
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun SpendingDonutChart(
    items: List<CategorySpend>,
    totalExpenseCents: Long,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty() || totalExpenseCents <= 0L) {
        EmptyChartPlaceholder(
            message = "Record expenses this month to visualize category distribution.",
            modifier = modifier
        )
        return
    }

    var selectedIndex by remember(items) { mutableIntStateOf(0) }
    val sweepProgress = remember(items) { Animatable(0f) }
    LaunchedEffect(items) {
        sweepProgress.snapTo(0f)
        sweepProgress.animateTo(1f, animationSpec = tween(durationMillis = 650))
    }

    val topItems = items.take(7)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val selected = topItems.getOrNull(selectedIndex) ?: topItems.first()

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .size(186.dp)
            ) {
                val strokeWidth = 28.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                val arcSize = Size(diameter, diameter)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                var startAngle = -90f
                val gapDegrees = if (topItems.size > 1) 2.5f else 0f
                topItems.forEachIndexed { idx, item ->
                    val rawSweep = (item.percentage * 360f) * sweepProgress.value
                    val sweep = (rawSweep - gapDegrees).coerceAtLeast(1f)
                    val color = ChartSwatches[idx % ChartSwatches.size]
                    val activeStroke = if (idx == selectedIndex) strokeWidth + 5.dp.toPx() else strokeWidth
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = activeStroke, cap = StrokeCap.Butt)
                    )
                    startAngle += rawSweep
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = selected.category,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = FinanceFormatters.formatCents(selected.amountCents, currencySymbol),
                    style = MonoFigureMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${(selected.percentage * 100f).roundToInt()}% of spend",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        topItems.forEachIndexed { idx, item ->
            val color = ChartSwatches[idx % ChartSwatches.size]
            val isSelected = idx == selectedIndex
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        else Color.Transparent
                    )
                    .clickable { selectedIndex = idx }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = item.category,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${(item.percentage * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 10.dp)
                )
                Text(
                    text = FinanceFormatters.formatCents(item.amountCents, currencySymbol),
                    style = MonoFigureSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun CashflowBarChart(
    months: List<MonthlyCashflow>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val maxVal = months.maxOfOrNull { max(it.incomeCents, it.expenseCents) } ?: 0L
    if (months.isEmpty() || maxVal <= 0L) {
        EmptyChartPlaceholder(
            message = "Monthly income vs. expense bars appear once transactions are logged.",
            modifier = modifier
        )
        return
    }

    val financeColors = LocalFinanceColors.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val anim = remember(months) { Animatable(0f) }
    LaunchedEffect(months) {
        anim.snapTo(0f)
        anim.animateTo(1f, animationSpec = tween(durationMillis = 600))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            LegendDot(color = financeColors.income, label = "Income")
            LegendDot(color = financeColors.expense, label = "Expense")
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "Peak: ${FinanceFormatters.formatCompactCents(maxVal, currencySymbol)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
        ) {
            val h = size.height
            val w = size.width
            // Grid lines
            for (i in 0..3) {
                val y = h * (i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val groupWidth = w / months.size
            val barWidth = (groupWidth * 0.28f).coerceAtMost(18.dp.toPx())
            val gap = 4.dp.toPx()

            months.forEachIndexed { idx, m ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val incomeRatio = (m.incomeCents.toFloat() / maxVal.toFloat()) * anim.value
                val expenseRatio = (m.expenseCents.toFloat() / maxVal.toFloat()) * anim.value

                val incHeight = (h * incomeRatio).coerceAtLeast(if (m.incomeCents > 0) 3.dp.toPx() else 0f)
                val expHeight = (h * expenseRatio).coerceAtLeast(if (m.expenseCents > 0) 3.dp.toPx() else 0f)

                if (incHeight > 0f) {
                    drawRoundRect(
                        color = financeColors.income,
                        topLeft = Offset(centerX - barWidth - gap / 2f, h - incHeight),
                        size = Size(barWidth, incHeight),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
                if (expHeight > 0f) {
                    drawRoundRect(
                        color = financeColors.expense,
                        topLeft = Offset(centerX + gap / 2f, h - expHeight),
                        size = Size(barWidth, expHeight),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            months.forEach { m ->
                Text(
                    text = m.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun DailyCumulativeLineChart(
    points: List<DailySpendPoint>,
    totalBudgetLimitCents: Long,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val maxSpend = points.maxOfOrNull { it.cumulativeCents } ?: 0L
    val chartMax = max(maxSpend, totalBudgetLimitCents)
    if (points.isEmpty() || chartMax <= 0L) {
        EmptyChartPlaceholder(
            message = "Daily cumulative spending curve appears once expenses are added.",
            modifier = modifier
        )
        return
    }

    val lineColor = MaterialTheme.colorScheme.primary
    val budgetColor = LocalFinanceColors.current.warning
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            LegendDot(color = lineColor, label = "Cumulative Spend")
            if (totalBudgetLimitCents > 0L) {
                LegendDot(
                    color = budgetColor,
                    label = "Budget (${FinanceFormatters.formatCompactCents(totalBudgetLimitCents, currencySymbol)})"
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val w = size.width
            val h = size.height

            for (i in 0..2) {
                val y = h * (i / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (totalBudgetLimitCents > 0L) {
                val budgetY = h - (h * (totalBudgetLimitCents.toFloat() / chartMax.toFloat()))
                drawLine(
                    color = budgetColor,
                    start = Offset(0f, budgetY),
                    end = Offset(w, budgetY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            }

            val stepX = if (points.size > 1) w / (points.size - 1).toFloat() else w
            val linePath = Path()
            val fillPath = Path()

            points.forEachIndexed { idx, pt ->
                val x = idx * stepX
                val y = h - (h * (pt.cumulativeCents.toFloat() / chartMax.toFloat()))
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
                if (idx == points.lastIndex) {
                    fillPath.lineTo(x, h)
                    fillPath.close()
                }
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.28f),
                        lineColor.copy(alpha = 0.02f)
                    )
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Day 1",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Day ${points.size / 2}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Day ${points.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyChartPlaceholder(message: String, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(16.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
