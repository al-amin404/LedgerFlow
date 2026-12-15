package com.example.ui.components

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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.WalletEntity
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoFigureLarge
import com.example.ui.theme.MonoFigureSmall
import com.example.ui.theme.WalletSwatches
import com.example.util.FinanceFormatters
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private data class GoalTemplateOption(
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val suggestedTargetCents: Long,
    val noteHint: String
)

private val DefaultGoalTemplates = listOf(
    GoalTemplateOption("Emergency Fund", "SAVINGS", 0xFF0B6E4FL, 50_000_00L, "6 months rainy day cushion"),
    GoalTemplateOption("New Smartphone", "PHONE", 0xFF2563EBL, 40_000_00L, "Upgrade phone"),
    GoalTemplateOption("Dream Trip", "TRAVEL", 0xFF0891B2L, 60_000_00L, "Flights & stay"),
    GoalTemplateOption("Laptop", "FREELANCE", 0xFF7C3AEDL, 100_000_00L, "Work & study machine"),
    GoalTemplateOption("Dream Bike", "BIKE", 0xFFD94E41L, 150_000_00L, "Daily commute freedom"),
    GoalTemplateOption("Education", "EDUCATION", 0xFF0284C7L, 80_000_00L, "Courses & tuition"),
    GoalTemplateOption("Home Fund", "HOME", 0xFFF59E0BL, 250_000_00L, "Down payment & furnishings")
)

private enum class TimelinePreset(val label: String, val monthsAhead: Int?) {
    FLEXIBLE("Flexible", null),
    ONE_MONTH("1 Month", 1),
    THREE_MONTHS("3 Months", 3),
    SIX_MONTHS("6 Months", 6),
    ONE_YEAR("1 Year", 12),
    TWO_YEARS("2 Years", 24),
    CUSTOM("Custom", -1)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalEditorWorkflowSheet(
    initialGoal: SavingsGoalEntity?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long,
        name: String,
        targetCents: Long,
        savedCents: Long,
        targetDateMillis: Long?,
        colorHex: Long,
        iconKey: String,
        note: String
    ) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialGoal != null

    // When editing start on details step (Step 1) with existing target loaded; when creating start on Target Amount keypad (Step 0)
    var step by remember(initialGoal?.id) { mutableIntStateOf(if (isEditing) 1 else 0) }
    var amountExpr by remember(initialGoal?.id) {
        mutableStateOf(initialGoal?.let { formatEditableCents(it.targetCents) } ?: "")
    }
    var name by remember(initialGoal?.id) { mutableStateOf(initialGoal?.name ?: "") }
    var note by remember(initialGoal?.id) { mutableStateOf(initialGoal?.note ?: "") }
    var targetDateMillis by remember(initialGoal?.id) { mutableStateOf(initialGoal?.targetDateMillis) }
    var selectedTimelineTag by remember(initialGoal?.id) {
        mutableStateOf(
            if (initialGoal?.targetDateMillis != null) TimelinePreset.CUSTOM else TimelinePreset.FLEXIBLE
        )
    }
    var selectedIconKey by remember(initialGoal?.id) {
        mutableStateOf(initialGoal?.iconKey?.ifBlank { "SAVINGS" } ?: "TROPHY")
    }
    var selectedColor by remember(initialGoal?.id) {
        mutableLongStateOf(initialGoal?.colorHex ?: 0xFF0B6E4FL)
    }

    var showCustomIconPicker by remember { mutableStateOf(false) }
    var showCustomColorPicker by remember { mutableStateOf(false) }
    var showTargetDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val evaluatedTargetCents = remember(amountExpr) {
        FinanceFormatters.evaluateAmountExpression(amountExpr)
    }
    val iconStripKeys = remember(selectedIconKey) {
        if (FinanceIcons.goalIconKeys.contains(selectedIconKey)) FinanceIcons.goalIconKeys
        else listOf(selectedIconKey) + FinanceIcons.goalIconKeys
    }
    val swatchList = remember(selectedColor) {
        if (WalletSwatches.contains(selectedColor)) WalletSwatches
        else listOf(selectedColor) + WalletSwatches
    }
    val accent = Color(selectedColor)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("goal_editor_workflow_sheet")
        ) {
            if (step == 0) {
                // STEP 0: Target Amount with calculator keypad
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEditing) "Update Target Amount" else "Goal Target Amount",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "How much do you want to save?",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Step 1 / 2",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = financeColors.cardElevated,
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Target",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val display = if (amountExpr.isEmpty()) "$currencySymbol 0" else "$currencySymbol $amountExpr"
                            Text(
                                text = display,
                                style = MonoFigureLarge.copy(fontSize = 26.sp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("goal_target_amount_display")
                            )
                        }
                        if (amountExpr.any { it == '+' || it == '-' || it == '×' || it == '÷' } && evaluatedTargetCents != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "= ${FinanceFormatters.formatCents(evaluatedTargetCents, currencySymbol)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Target Presets
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    listOf(5_000L, 10_000L, 25_000L, 50_000L, 100_000L).forEach { presetWhole ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = financeColors.cardElevated,
                            border = BorderStroke(1.dp, financeColors.cardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    amountExpr = presetWhole.toString()
                                    errorText = null
                                }
                                .testTag("goal_quick_target_$presetWhole")
                        ) {
                            Text(
                                text = "$currencySymbol${formatCompactWhole(presetWhole)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                CalculatorKeypad(
                    onKeyPress = { key ->
                        errorText = null
                        amountExpr = applyCalculatorKey(amountExpr, key)
                    }
                )

                if (errorText != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (evaluatedTargetCents == null || evaluatedTargetCents <= 0L) {
                            errorText = "Enter a target amount greater than zero."
                        } else {
                            errorText = null
                            step = 1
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
                        .testTag("goal_step1_next")
                ) {
                    Text(
                        text = "Next Step",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                // STEP 1: Create New Goal / Edit Goal Details (matching Create New Goal screenshot)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = {
                            errorText = null
                            step = 0
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("goal_details_back_arrow")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Edit target amount"
                        )
                    }
                    Text(
                        text = if (isEditing) "Edit Goal" else "Create New Goal",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                errorText = null
                                step = 0
                            }
                            .testTag("goal_target_summary_pill")
                    ) {
                        Text(
                            text = FinanceFormatters.formatCents(evaluatedTargetCents ?: 0L, currencySymbol),
                            style = MonoFigureSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Goal Templates
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Quick Goal Templates",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    DefaultGoalTemplates.forEach { tpl ->
                        val active = name.equals(tpl.name, ignoreCase = true)
                        val tplColor = Color(tpl.colorHex)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) tplColor.copy(alpha = 0.16f) else financeColors.cardElevated,
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) tplColor else financeColors.cardBorder
                            ),
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    name = tpl.name
                                    selectedIconKey = tpl.iconKey
                                    selectedColor = tpl.colorHex
                                    if (note.isBlank()) note = tpl.noteHint
                                    if ((evaluatedTargetCents ?: 0L) <= 0L) {
                                        amountExpr = formatEditableCents(tpl.suggestedTargetCents)
                                    }
                                    errorText = null
                                }
                                .testTag("goal_template_${tpl.name.lowercase().replace(" ", "_")}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = FinanceIcons.categoryIcon(tpl.iconKey),
                                    contentDescription = null,
                                    tint = tplColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tpl.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Goal Name
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    placeholder = { Text("Goal Name (e.g. Dream Bike)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_name_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Motivation / Note
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = { Text("Motivation / Note (Optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_note_input")
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Target Timeline (Optional)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Target Timeline (Optional)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = targetDateMillis?.let { "By ${FinanceFormatters.formatShortDate(it)}" } ?: "Flexible",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("goal_timeline_label")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    TimelinePreset.entries.forEach { preset ->
                        val selected = selectedTimelineTag == preset
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else financeColors.cardElevated,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else financeColors.cardBorder
                            ),
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    when {
                                        preset.monthsAhead == null -> {
                                            selectedTimelineTag = TimelinePreset.FLEXIBLE
                                            targetDateMillis = null
                                        }
                                        preset.monthsAhead == -1 -> {
                                            showTargetDatePicker = true
                                        }
                                        else -> {
                                            selectedTimelineTag = preset
                                            val cal = Calendar.getInstance().apply {
                                                add(Calendar.MONTH, preset.monthsAhead)
                                            }
                                            targetDateMillis = cal.timeInMillis
                                        }
                                    }
                                }
                                .testTag("goal_timeline_${preset.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Select Icon
                Text(
                    text = "Select Icon",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    // "+" Custom icon picker tile
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = financeColors.cardElevated,
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showCustomIconPicker = true }
                            .testTag("goal_more_icons_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "More goal icons",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    iconStripKeys.forEach { key ->
                        val isSelected = selectedIconKey == key
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) accent.copy(alpha = 0.20f) else financeColors.cardElevated,
                            border = BorderStroke(
                                width = if (isSelected) 1.8.dp else 1.dp,
                                color = if (isSelected) accent else financeColors.cardBorder
                            ),
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedIconKey = key }
                                .testTag("goal_icon_$key")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = FinanceIcons.categoryIcon(key),
                                    contentDescription = key,
                                    tint = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Select Color
                Text(
                    text = "Select Color",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    RainbowColorPickerButton(
                        isCustomSelected = !WalletSwatches.contains(selectedColor),
                        onClick = { showCustomColorPicker = true },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("goal_custom_color_button")
                    )

                    swatchList.forEach { swatch ->
                        val selected = selectedColor == swatch
                        val swatchColor = Color(swatch)
                        val checkColor = if (swatchColor.luminance() > 0.55f) Color.Black else Color.White
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .then(
                                    if (selected) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColor = swatch }
                                .testTag("goal_color_swatch_$swatch")
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = checkColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (errorText != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Bottom Action Row: Back | Save Goal
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            errorText = null
                            step = 0
                        },
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("goal_back_button")
                    ) {
                        Text("Back", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            val targetCents = evaluatedTargetCents ?: 0L
                            when {
                                name.isBlank() -> errorText = "Please enter a goal name."
                                targetCents <= 0L -> {
                                    errorText = "Enter a target amount greater than zero."
                                    step = 0
                                }
                                else -> onSave(
                                    initialGoal?.id ?: 0L,
                                    name.trim(),
                                    targetCents,
                                    initialGoal?.savedCents ?: 0L,
                                    targetDateMillis,
                                    selectedColor,
                                    selectedIconKey,
                                    note.trim()
                                )
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(52.dp)
                            .testTag("save_goal_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Goal", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showCustomIconPicker) {
        CategoryIconPickerDialog(
            selectedIconKey = selectedIconKey,
            accentColor = accent,
            onDismiss = { showCustomIconPicker = false },
            onSelectIcon = { selectedIconKey = it }
        )
    }

    if (showCustomColorPicker) {
        CustomColorPickerDialog(
            initialColorHex = selectedColor,
            onDismiss = { showCustomColorPicker = false },
            onColorSelected = {
                selectedColor = it
                showCustomColorPicker = false
            }
        )
    }

    if (showTargetDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = targetDateMillis ?: Calendar.getInstance().apply {
                add(Calendar.MONTH, 6)
            }.timeInMillis
        )
        DatePickerDialog(
            onDismissRequest = { showTargetDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            targetDateMillis = it
                            selectedTimelineTag = TimelinePreset.CUSTOM
                        }
                        showTargetDatePicker = false
                    }
                ) { Text("Set Date") }
            },
            dismissButton = {
                TextButton(onClick = { showTargetDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalManageSheet(
    goal: SavingsGoalEntity,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDeposit: () -> Unit,
    onWithdraw: () -> Unit,
    onDelete: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = Color(goal.colorHex)
    val remaining = (goal.targetCents - goal.savedCents).coerceAtLeast(0L)
    val pct = if (goal.targetCents > 0L) {
        ((goal.savedCents.toFloat() / goal.targetCents.toFloat()) * 100f).roundToInt().coerceIn(0, 999)
    } else 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
                .testTag("goal_manage_sheet")
        ) {
            // Header row: Goal Icon + Name + Progress summary + Edit pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = FinanceIcons.categoryIcon(goal.iconKey),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${FinanceFormatters.formatCents(goal.savedCents, currencySymbol)} of ${FinanceFormatters.formatCents(goal.targetCents, currencySymbol)} ($pct%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("manage_goal_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }

            // Remaining to reach target / Achieved card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = accent.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = if (remaining > 0L) "Remaining to reach target" else "Target achieved",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (remaining > 0L) {
                            FinanceFormatters.formatCents(remaining, currencySymbol)
                        } else {
                            FinanceFormatters.formatCents(goal.savedCents, currencySymbol)
                        },
                        style = MonoFigureSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (remaining > 0L) accent else financeColors.income
                    )
                }
            }

            // Deposit & Withdraw buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onDeposit,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("manage_goal_deposit_button")
                ) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Deposit", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onWithdraw,
                    enabled = goal.savedCents > 0L,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = financeColors.warning,
                        contentColor = Color.Black,
                        disabledContainerColor = financeColors.cardElevated,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("manage_goal_withdraw_button")
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Withdraw", fontWeight = FontWeight.Bold)
                }
            }

            // Delete Goal destructive text button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("manage_goal_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Goal", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalFundsSheet(
    goal: SavingsGoalEntity,
    wallets: List<WalletEntity>,
    isWithdraw: Boolean,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (amountCents: Long, walletId: Long?, timestampMillis: Long) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = Color(goal.colorHex)
    val remaining = (goal.targetCents - goal.savedCents).coerceAtLeast(0L)

    var selectedWalletId by remember(wallets) { mutableStateOf<Long?>(wallets.firstOrNull()?.id) }
    var amountExpr by remember { mutableStateOf("") }
    var timestampMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isCustomDateSelected by remember { mutableStateOf(false) }
    var showDateTimeDialog by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val evaluatedCents = remember(amountExpr) {
        FinanceFormatters.evaluateAmountExpression(amountExpr)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
                .testTag(if (isWithdraw) "goal_withdraw_sheet" else "goal_deposit_sheet")
        ) {
            // Header: "Deposit to <Goal>" + Now pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isWithdraw) "Withdraw from ${goal.name}" else "Deposit to ${goal.name}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isCustomDateSelected) MaterialTheme.colorScheme.primaryContainer else financeColors.cardElevated,
                    border = BorderStroke(
                        1.dp,
                        if (isCustomDateSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else financeColors.cardBorder
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showDateTimeDialog = true }
                        .testTag("goal_funds_datetime_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = if (isCustomDateSelected) Icons.Rounded.CalendarToday else Icons.Rounded.Schedule,
                            contentDescription = "Select date and time",
                            tint = if (isCustomDateSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCustomDateSelected) FinanceFormatters.formatChipDateTime(timestampMillis) else "Now",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isCustomDateSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // From Wallet / To Wallet selector cards
            Text(
                text = if (isWithdraw) "To Wallet" else "From Wallet",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                wallets.forEach { wallet ->
                    val selected = selectedWalletId == wallet.id
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            financeColors.cardElevated
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else financeColors.cardBorder
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedWalletId = wallet.id }
                            .testTag("goal_funds_wallet_${wallet.id}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = wallet.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = FinanceFormatters.formatCents(wallet.balanceCents, currencySymbol),
                                style = MonoFigureSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Track Only option (walletId = null)
                val trackSelected = selectedWalletId == null
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (trackSelected) MaterialTheme.colorScheme.primaryContainer else financeColors.cardElevated,
                    border = BorderStroke(
                        width = if (trackSelected) 1.5.dp else 1.dp,
                        color = if (trackSelected) MaterialTheme.colorScheme.primary else financeColors.cardBorder
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selectedWalletId = null }
                        .testTag("goal_funds_track_only")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "Track Only",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (trackSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "No wallet impact",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Amount Box
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = financeColors.cardElevated,
                border = BorderStroke(1.dp, financeColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Amount",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val displayString = if (amountExpr.isEmpty()) "$currencySymbol 0" else "$currencySymbol $amountExpr"
                        Text(
                            text = displayString,
                            style = MonoFigureLarge.copy(fontSize = 26.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("goal_funds_amount_display")
                        )
                    }
                    if (amountExpr.any { it == '+' || it == '-' || it == '×' || it == '÷' } && evaluatedCents != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "= ${FinanceFormatters.formatCents(evaluatedCents, currencySymbol)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick amount preset pills (+500, +1000, +2000, +5000, Complete Goal / Withdraw All)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                listOf(500_00L, 1000_00L, 2000_00L, 5000_00L).forEach { addCents ->
                    val labelWhole = (addCents / 100L).toString()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = financeColors.cardElevated,
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val nextCents = (evaluatedCents ?: 0L) + addCents
                                amountExpr = formatEditableCents(
                                    if (isWithdraw && goal.savedCents > 0L) {
                                        nextCents.coerceAtMost(goal.savedCents)
                                    } else {
                                        nextCents
                                    }
                                )
                                errorText = null
                            }
                            .testTag("goal_quick_add_$labelWhole")
                    ) {
                        Text(
                            text = "+$currencySymbol$labelWhole",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }

                if (!isWithdraw && remaining > 0L) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accent),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                amountExpr = formatEditableCents(remaining)
                                errorText = null
                            }
                            .testTag("goal_complete_amount_chip")
                    ) {
                        Text(
                            text = "Complete Goal",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                } else if (isWithdraw && goal.savedCents > 0L) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = financeColors.warning.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, financeColors.warning),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                amountExpr = formatEditableCents(goal.savedCents)
                                errorText = null
                            }
                            .testTag("goal_withdraw_all_chip")
                    ) {
                        Text(
                            text = "Withdraw All",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = financeColors.warning,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4x4 Calculator Keypad
            CalculatorKeypad(
                onKeyPress = { key ->
                    errorText = null
                    amountExpr = applyCalculatorKey(amountExpr, key)
                }
            )

            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Bottom Row: Back | Confirm
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("goal_funds_back_button")
                ) {
                    Text(
                        text = "Back",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = {
                        val cents = evaluatedCents ?: 0L
                        when {
                            cents <= 0L -> errorText = "Enter an amount greater than zero."
                            isWithdraw && cents > goal.savedCents ->
                                errorText = "Cannot withdraw more than ${FinanceFormatters.formatCents(goal.savedCents, currencySymbol)}."
                            else -> onConfirm(cents, selectedWalletId, timestampMillis)
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isWithdraw) financeColors.warning else accent,
                        contentColor = if (isWithdraw) Color.Black else Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("goal_funds_confirm_button")
                ) {
                    Text("Confirm", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDateTimeDialog) {
        CustomDateTimeDialog(
            initialMillis = timestampMillis,
            onDismiss = { showDateTimeDialog = false },
            onConfirm = { newMillis ->
                timestampMillis = newMillis
                isCustomDateSelected = true
                showDateTimeDialog = false
            }
        )
    }
}

private fun applyCalculatorKey(expr: String, key: String): String {
    return when (key) {
        "BACK" -> if (expr.isNotEmpty()) expr.dropLast(1) else expr
        ".", "+", "-", "×", "÷" -> {
            if (expr.isNotEmpty()) {
                val last = expr.last()
                val ops = setOf('+', '-', '×', '÷', '.')
                if (last in ops) {
                    expr.dropLast(1) + key
                } else if (key != "." || !expr.substringAfterLast('+').substringAfterLast('-').substringAfterLast('×').substringAfterLast('÷').contains('.')) {
                    expr + key
                } else {
                    expr
                }
            } else if (key == ".") {
                "0."
            } else {
                expr
            }
        }
        else -> {
            if (expr == "0") key
            else if (expr.length < 18) expr + key
            else expr
        }
    }
}

private fun formatEditableCents(cents: Long): String {
    val whole = cents / 100L
    val rem = cents % 100L
    return if (rem == 0L) whole.toString() else String.format(Locale.US, "%.2f", cents / 100.0)
}

private fun formatCompactWhole(wholeAmount: Long): String {
    return if (wholeAmount >= 1_000L && wholeAmount % 1_000L == 0L) {
        "${wholeAmount / 1_000L}K"
    } else {
        wholeAmount.toString()
    }
}
