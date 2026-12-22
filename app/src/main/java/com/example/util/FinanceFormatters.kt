package com.example.util

import com.example.data.local.entity.WalletEntity
import com.example.data.model.FeeType
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object FinanceFormatters {
    fun formatCents(
        cents: Long,
        currencySymbol: String,
        showPlus: Boolean = false,
        spaceAfterSymbol: Boolean = true
    ): String {
        val negative = cents < 0
        val absValue = abs(cents) / 100.0
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val formatted = nf.format(absValue)
        val sep = if (spaceAfterSymbol) " " else ""
        return when {
            negative -> "-$currencySymbol$sep$formatted"
            showPlus && cents > 0 -> "+$currencySymbol$sep$formatted"
            else -> "$currencySymbol$sep$formatted"
        }
    }

    const val HIDDEN_BALANCE_MASK = "••••"

    fun formatBalanceCents(
        cents: Long,
        currencySymbol: String,
        hideBalance: Boolean,
        showPlus: Boolean = false,
        spaceAfterSymbol: Boolean = true
    ): String {
        return if (hideBalance) {
            val sep = if (spaceAfterSymbol) " " else ""
            "$currencySymbol$sep$HIDDEN_BALANCE_MASK"
        } else {
            formatCents(cents, currencySymbol, showPlus, spaceAfterSymbol)
        }
    }

    fun formatCompactCents(cents: Long, currencySymbol: String): String {
        val absVal = abs(cents) / 100.0
        val prefix = if (cents < 0) "-" else ""
        return when {
            absVal >= 1_000_000 -> String.format(Locale.US, "%s%s%.1fM", prefix, currencySymbol, absVal / 1_000_000.0)
            absVal >= 1_000 -> String.format(Locale.US, "%s%s%.1fK", prefix, currencySymbol, absVal / 1_000.0)
            else -> String.format(Locale.US, "%s%s%.0f", prefix, currencySymbol, absVal)
        }
    }

    fun parseAmountToCents(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toDoubleOrNull() ?: return null
        if (parsed.isNaN() || parsed.isInfinite() || parsed < 0.0) return null
        return (parsed * 100.0).roundToLong()
    }

    fun computeTransferFeeCents(wallet: WalletEntity?, amountCents: Long): Long {
        if (wallet == null || wallet.feeValue <= 0.0 || amountCents <= 0L) return 0L
        return when (FeeType.fromRaw(wallet.feeType)) {
            FeeType.PERCENT -> ((amountCents.toDouble() * wallet.feeValue) / 100.0).roundToLong()
            FeeType.FIXED -> (wallet.feeValue * 100.0).roundToLong()
        }
    }

    fun greetingForHour(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String {
        return when (hourOfDay) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..20 -> "Good Evening"
            else -> "Good Night"
        }
    }

    fun monthKeyFromMillis(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", year, month)
    }

    fun currentMonthKey(): String = monthKeyFromMillis(System.currentTimeMillis())

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        val parts = monthKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return monthKeyFromMillis(cal.timeInMillis)
    }

    fun formatMonthLabel(monthKey: String): String {
        val parts = monthKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: return monthKey
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: return monthKey) - 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    fun formatShortMonthLabel(monthKey: String): String {
        val parts = monthKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: return monthKey
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: return monthKey) - 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMM", Locale.getDefault()).format(cal.time)
    }

    fun daysInMonth(monthKey: String): Int {
        val parts = monthKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun dayOfMonth(millis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.DAY_OF_MONTH)
    }

    fun formatShortDate(millis: Long): String {
        return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))
    }

    fun formatShortHistoryDate(millis: Long): String {
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(millis))
    }

    fun formatFullTicketDate(millis: Long): String {
        return SimpleDateFormat("EEEE, dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(millis))
    }

    fun formatChipDateTime(millis: Long): String {
        return SimpleDateFormat("d MMM • h:mm a", Locale.getDefault()).format(Date(millis))
    }

    fun formatPickerDayDate(millis: Long): String {
        return SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        return SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(millis))
    }

    /**
     * Evaluates simple calculator expressions such as "250+75", "1200/4", "150*2-25"
     * into cents. Returns null if invalid or negative.
     */
    fun evaluateAmountExpression(raw: String): Long? {
        val cleaned = raw.trim()
            .replace(",", "")
            .replace(" ", "")
            .replace('×', '*')
            .replace('÷', '/')
        if (cleaned.isEmpty()) return null

        // Fast path: plain number
        if (!cleaned.any { it == '+' || it == '-' || it == '*' || it == '/' }) {
            return parseAmountToCents(cleaned)
        }

        // Tokenize numbers and operators
        val numbers = mutableListOf<Double>()
        val ops = mutableListOf<Char>()
        val current = StringBuilder()

        for (i in cleaned.indices) {
            val ch = cleaned[i]
            if (ch.isDigit() || ch == '.') {
                current.append(ch)
            } else if (ch == '+' || ch == '-' || ch == '*' || ch == '/') {
                if (current.isEmpty()) {
                    if (ch == '-' && numbers.isEmpty() && current.isEmpty()) {
                        current.append(ch)
                        continue
                    }
                    return null
                }
                val num = current.toString().toDoubleOrNull() ?: return null
                numbers.add(num)
                current.clear()
                ops.add(ch)
            } else {
                return null
            }
        }
        if (current.isEmpty()) {
            // Trailing operator: evaluate prefix before trailing operator if possible
            if (numbers.isEmpty()) return null
            if (ops.size >= numbers.size) {
                ops.removeAt(ops.lastIndex)
            }
        } else {
            val num = current.toString().toDoubleOrNull() ?: return null
            numbers.add(num)
        }

        if (numbers.isEmpty() || numbers.size != ops.size + 1) return null

        // Pass 1: * and /
        val reducedNums = mutableListOf(numbers[0])
        val reducedOps = mutableListOf<Char>()
        for (i in ops.indices) {
            val op = ops[i]
            val rhs = numbers[i + 1]
            if (op == '*' || op == '/') {
                val lhs = reducedNums.removeAt(reducedNums.lastIndex)
                val res = if (op == '*') lhs * rhs else {
                    if (rhs == 0.0) return null
                    lhs / rhs
                }
                reducedNums.add(res)
            } else {
                reducedNums.add(rhs)
                reducedOps.add(op)
            }
        }

        // Pass 2: + and -
        var result = reducedNums[0]
        for (i in reducedOps.indices) {
            val rhs = reducedNums[i + 1]
            result = if (reducedOps[i] == '+') result + rhs else result - rhs
        }

        if (result.isNaN() || result.isInfinite() || result < 0.0) return null
        return (result * 100.0).roundToLong()
    }
}
