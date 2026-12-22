package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.CalibrationRecommendation
import com.example.domain.DayAdherence
import com.example.domain.WeightEntry
import com.example.ui.MainUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.SportyCard
import com.example.ui.theme.AmberEnergy
import com.example.ui.theme.CyanHydration
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.VioletRecovery

@Composable
fun HistoryStatsScreen(
    state: MainUiState,
    onToggleMeal: (String, String) -> Unit,
    onAdjustWater: (String, Int) -> Unit,
    onLogWeight: (Double, String) -> Unit,
    onRunCalibration: (Boolean) -> Unit,
    onApplyCalibration: (CalibrationRecommendation) -> Unit,
    onDismissCalibration: () -> Unit,
    onResetCalibration: () -> Unit
) {
    var editingDay by remember { mutableStateOf<DayAdherence?>(null) }
    var showWeightDialog by remember { mutableStateOf(false) }

    val stats = state.adherenceStats

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("history_stats_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "آمار، پایبندی و روند وزن",
                subtitle = "کارنامه ۷ روز اخیر و ثبت جبرانی وعده‌های جاافتاده"
            )
        }

        // 7-Day Adherence Scorecard
        item {
            SportyCard(modifier = Modifier.testTag("adherence_summary_card")) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("کارنامه پایبندی ۷ روزه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("وزن‌دهی ۷۰٪ تغذیه • ۳۰٪ آب‌رسانی", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${stats.overallAdherence}%",
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdherenceMiniTile("وعده‌ها", "${stats.mealAdherence}%", "${stats.totalMealsEaten}/${stats.totalMealsPlanned}", EmeraldPrimary, Modifier.weight(1f))
                        AdherenceMiniTile("آب‌رسانی", "${stats.waterAdherence}%", "${stats.totalWaterLogged}/${stats.totalWaterTarget} لیوان", CyanHydration, Modifier.weight(1f))
                    }

                    if (stats.feedback.isNotBlank()) {
                        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(stats.feedback, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(stats.monthAdjustmentAdvice, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Weekly Auto-Calibration Loop Card
        item {
            val hasOffset = state.profile.calorieOffset != 0 || state.profile.proteinOffset != 0 ||
                state.profile.carbsOffset != 0 || state.profile.fatsOffset != 0
            SportyCard(modifier = Modifier.testTag("weekly_calibration_card")) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VioletRecovery)
                            Column {
                                Text("تحلیل و آپدیت خودکار هفتگی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (state.profile.lastCalibrationDate.isNotBlank()) {
                                        "آخرین کالیبراسیون: ${state.profile.lastCalibrationDate}"
                                    } else {
                                        "تنظیم خودکار کالری، ماکرو و ساده‌سازی وعده‌ها"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (hasOffset) {
                            TextButton(onClick = onResetCalibration, modifier = Modifier.testTag("reset_calibration_button")) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("بازنشانی")
                            }
                        }
                    }

                    if (hasOffset || state.profile.lastCalibrationSummary.isNotBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = VioletRecovery.copy(alpha = 0.12f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    "تعدیل فعال: کالری ${if (state.profile.calorieOffset >= 0) "+" else ""}${state.profile.calorieOffset} | پروتئین ${if (state.profile.proteinOffset >= 0) "+" else ""}${state.profile.proteinOffset}g | کربوهیدرات ${if (state.profile.carbsOffset >= 0) "+" else ""}${state.profile.carbsOffset}g",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = VioletRecovery
                                )
                                if (state.profile.lastCalibrationSummary.isNotBlank()) {
                                    Text(
                                        state.profile.lastCalibrationSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onRunCalibration(false) },
                            enabled = !state.isCalibrating,
                            modifier = Modifier
                                .weight(0.64f)
                                .height(48.dp)
                                .testTag("run_calibration_button")
                        ) {
                            if (state.isCalibrating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("در حال تحلیل...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تحلیل هوشمند AI")
                            }
                        }
                        OutlinedButton(
                            onClick = { onRunCalibration(true) },
                            enabled = !state.isCalibrating,
                            modifier = Modifier
                                .weight(0.36f)
                                .height(48.dp)
                                .testTag("run_offline_calibration_button")
                        ) {
                            Icon(Icons.Rounded.OfflineBolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("آفلاین")
                        }
                    }
                }
            }
        }

        // 7-Day Bar Chart (Compose Canvas)
        item {
            SportyCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("نمودار ستونی پایبندی ۷ روز اخیر", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    AdherenceBarChart(days = state.past7Days.reversed())
                }
            }
        }

        // Weight Trend Chart + Fasted Weight Logger
        item {
            SportyCard(modifier = Modifier.testTag("weight_chart_card")) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.MonitorWeight, contentDescription = null, tint = AmberEnergy)
                            Column {
                                Text("روند وزن بدنی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("فعلی: ${state.profile.currentWeight}kg • هدف: ${state.profile.targetWeight}kg", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Button(
                            onClick = { showWeightDialog = true },
                            modifier = Modifier.height(48.dp).testTag("log_weight_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ثبت وزن")
                        }
                    }

                    WeightLineChart(weights = state.weights)
                }
            }
        }

        // Interactive 7-Day Makeup Logging List
        item {
            Text("ویرایش و ثبت جبرانی روزها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        items(state.past7Days, key = { it.date }) { day ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { editingDay = day }
                    .testTag("history_day_${day.date}"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(day.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "وعده‌ها: ${day.eaten.size}/${day.totalMeals}  •  آب: ${day.water}/${day.waterTarget} لیوان",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (day.overallPct >= 80) EmeraldPrimary.copy(alpha = 0.16f) else AmberEnergy.copy(alpha = 0.16f)
                        ) {
                            Text(
                                "${day.overallPct}%",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (day.overallPct >= 80) EmeraldPrimary else AmberEnergy
                            )
                        }
                        Icon(Icons.Rounded.Edit, contentDescription = "ویرایش روز", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    // Reactive day editor dialog reading live state from state.past7Days
    editingDay?.let { target ->
        val liveDay = state.past7Days.firstOrNull { it.date == target.date } ?: target
        AlertDialog(
            onDismissRequest = { editingDay = null },
            title = { Text("ویرایش ${liveDay.label}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("آب مصرفی: ${liveDay.water}/${liveDay.waterTarget}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledIconButton(onClick = { onAdjustWater(liveDay.date, -1) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Remove, contentDescription = "کاهش آب")
                            }
                            FilledIconButton(onClick = { onAdjustWater(liveDay.date, 1) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = "افزایش آب")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    liveDay.dayMeals.forEach { meal ->
                        val eaten = meal.id in liveDay.eaten
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleMeal(liveDay.date, meal.id) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                if (eaten) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (eaten) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text("${meal.time} • ${meal.name}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingDay = null }) { Text("بستن") }
            }
        )
    }

    if (showWeightDialog) {
        var weightText by remember { mutableStateOf(state.profile.currentWeight.toString()) }
        var noteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWeightDialog = false },
            title = { Text("ثبت وزن ناشتای صبح", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("وزن فعلی (کیلوگرم)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("weight_dialog_input")
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("یادداشت کوتاه (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val w = weightText.toDoubleOrNull()
                    if (w != null) {
                        onLogWeight(w, noteText)
                        showWeightDialog = false
                    }
                }) { Text("ذخیره و بازتنظیم") }
            },
            dismissButton = {
                TextButton(onClick = { showWeightDialog = false }) { Text("انصراف") }
            }
        )
    }

    state.calibrationRecommendation?.let { rec ->
        AlertDialog(
            onDismissRequest = onDismissCalibration,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (rec.source == "gemini") Icons.Rounded.AutoAwesome else Icons.Rounded.OfflineBolt,
                        contentDescription = null,
                        tint = if (rec.source == "gemini") VioletRecovery else EmeraldPrimary
                    )
                    Text("پیشنهاد آپدیت خودکار هفتگی", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(rec.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("روند وزن: ${rec.weightTrendText}", style = MaterialTheme.typography.bodySmall)
                            Text("تغییر کالری: ${if (rec.calorieDelta >= 0) "+" else ""}${rec.calorieDelta} kcal", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("پروتئین: ${if (rec.proteinDelta >= 0) "+" else ""}${rec.proteinDelta}g • کربوهیدرات: ${if (rec.carbsDelta >= 0) "+" else ""}${rec.carbsDelta}g • چربی: ${if (rec.fatsDelta >= 0) "+" else ""}${rec.fatsDelta}g", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text(rec.missedMealPattern, style = MaterialTheme.typography.bodySmall, color = AmberEnergy, fontWeight = FontWeight.SemiBold)
                    Text(rec.mealSimplification, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(rec.hydrationAdvice, style = MaterialTheme.typography.bodySmall, color = CyanHydration)
                }
            },
            confirmButton = {
                Button(
                    onClick = { onApplyCalibration(rec) },
                    modifier = Modifier.testTag("apply_calibration_button")
                ) { Text("اعمال روی برنامه") }
            },
            dismissButton = {
                TextButton(onClick = onDismissCalibration) { Text("بستن") }
            }
        )
    }
}

@Composable
private fun AdherenceMiniTile(title: String, pct: String, detail: String, color: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.medium, color = color.copy(alpha = 0.12f)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(pct, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
            Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdherenceBarChart(days: List<DayAdherence>) {
    val track = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            if (days.isEmpty()) return@Canvas
            val barSlot = size.width / days.size
            val barWidth = (barSlot * 0.56f).coerceAtMost(28.dp.toPx())
            days.forEachIndexed { i, day ->
                val x = i * barSlot + (barSlot - barWidth) / 2f
                drawRoundRect(
                    color = track,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                val frac = (day.overallPct / 100f).coerceIn(0f, 1f)
                val barH = size.height * frac
                drawRoundRect(
                    color = if (day.overallPct >= 80) EmeraldPrimary else AmberEnergy,
                    topLeft = Offset(x, size.height - barH),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            days.forEach { day ->
                Text(
                    text = day.weekdayFa.take(2),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WeightLineChart(weights: List<WeightEntry>) {
    if (weights.size < 2) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (weights.isEmpty()) "اولین وزن خود را ثبت کنید تا نمودار ترسیم شود." else "ثبت‌شده: ${weights.first().weight} kg — با ثبت بعدی خط روند نمایش داده می‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    val recent = weights.takeLast(14)
    val minW = (recent.minOf { it.weight } - 1.0)
    val maxW = (recent.maxOf { it.weight } + 1.0)
    val range = (maxW - minW).coerceAtLeast(1.0)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        // Horizontal guide lines
        listOf(0f, 0.5f, 1f).forEach { frac ->
            val y = size.height * frac
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        val path = Path()
        val padX = 12.dp.toPx()
        val stepX = (size.width - padX * 2) / (recent.size - 1).coerceAtLeast(1)
        val pts = recent.mapIndexed { idx, entry ->
            val x = padX + idx * stepX
            val y = size.height - ((entry.weight - minW) / range).toFloat() * size.height
            Offset(x, y)
        }
        pts.forEachIndexed { idx, pt ->
            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
        }
        drawPath(path, color = EmeraldPrimary, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        pts.forEach { pt ->
            drawCircle(color = EmeraldPrimary, radius = 4.5.dp.toPx(), center = pt)
        }
    }
}
