package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.CustomSportEntry
import com.example.domain.NutritionEngine
import com.example.domain.SportAnalysis
import com.example.domain.SportsCatalog
import com.example.domain.TehranTime
import com.example.domain.UserProfile
import com.example.ui.components.SportyCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialProfile: UserProfile,
    isSaving: Boolean,
    isEditingExisting: Boolean,
    customSports: List<CustomSportEntry> = emptyList(),
    isLearningSport: Boolean = false,
    onLearnCustomSport: ((String, (SportAnalysis) -> Unit) -> Unit)? = null,
    onCancelEdit: (() -> Unit)? = null,
    onComplete: (UserProfile) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 5

    var name by remember { mutableStateOf(initialProfile.name.ifBlank { "ورزشکار" }) }
    var gender by remember { mutableStateOf(initialProfile.gender) }
    var ageText by remember { mutableStateOf(initialProfile.age.toString()) }
    var heightText by remember { mutableStateOf(initialProfile.height.toInt().toString()) }
    var currentWeightText by remember { mutableStateOf(initialProfile.currentWeight.toString()) }
    var targetWeightText by remember { mutableStateOf(initialProfile.targetWeight.toString()) }

    var selectedSportIds by remember {
        mutableStateOf(SportsCatalog.parseSelectedIds(initialProfile.sportId))
    }
    var customSportText by remember { mutableStateOf("") }
    var sportAnalysis by remember { mutableStateOf<SportAnalysis?>(null) }

    var selectedDays by remember { mutableStateOf(initialProfile.workoutDays.toSet()) }
    var workoutTime by remember { mutableStateOf(initialProfile.workoutTimeText.ifBlank { "20:30" }) }
    var intensityKey by remember { mutableStateOf(initialProfile.workoutIntensityKey) }

    var conditionKey by remember { mutableStateOf(initialProfile.healthConditionKey) }
    var customConditionText by remember {
        mutableStateOf(if (initialProfile.healthConditionKey == "custom") initialProfile.healthConditionText else "")
    }
    var strategyKey by remember { mutableStateOf(initialProfile.strategy) }

    BackHandler(enabled = step > 0 || isEditingExisting) {
        if (step > 0) step-- else onCancelEdit?.invoke()
    }

    val draftProfile = remember(
        name, gender, ageText, heightText, currentWeightText, targetWeightText,
        selectedSportIds, sportAnalysis, selectedDays, workoutTime, intensityKey,
        conditionKey, customConditionText, strategyKey
    ) {
        val combinedSport = SportsCatalog.combineSports(selectedSportIds)
        val isDualHybrid = sportAnalysis == null && selectedSportIds.size == 2
        val dualSummary = if (isDualHybrid) {
            val labels = selectedSportIds.map { SportsCatalog.shortName(SportsCatalog.byId(it)) }
            "${labels.joinToString(" + ")} • ضریب ترکیبی ${combinedSport.multiplier}"
        } else {
            ""
        }
        val effectiveMultiplier = sportAnalysis?.multiplier ?: combinedSport.multiplier
        val intensityMultDelta = when (intensityKey) {
            "light" -> -0.10
            "heavy" -> 0.12
            else -> 0.0
        }
        val finalMult = (effectiveMultiplier + intensityMultDelta).coerceIn(1.15, 2.2)
        val intensityText = when (intensityKey) {
            "light" -> "سبک ۴۰ دقیقه (فشار ملایم)"
            "heavy" -> "حرفه‌ای و سنگین ۹۰+ دقیقه (فشار بالا)"
            else -> "استاندارد ۶۰ تا ۷۵ دقیقه (فشار متوسط)"
        }
        val conditionText = when (conditionKey) {
            "lactose" -> "عدم تحمل لاکتوز (حساسیت به لبنیات)"
            "gluten" -> "سلیاک یا حساسیت به گلوتن"
            "fatty_liver" -> "کبد چرب (نیاز به غذای کم‌روغن و آنتی‌اکسیدان)"
            "diabetes" -> "دیابت یا مقاومت به انسولین (کنترل قند خون)"
            "custom" -> customConditionText.ifBlank { "حساسیت غذایی اختصاصی" }
            else -> "کاملاً سالم (بدون بیماری یا حساسیت)"
        }
        val orderedDays = TehranTime.weekdaysEn.filter { it in selectedDays }
        val scheduleLabel = if (orderedDays.isEmpty()) {
            "روزهای تمرینی منعطف"
        } else {
            orderedDays.joinToString("، ") { TehranTime.weekdayFa(it) }
        }
        initialProfile.copy(
            name = name.trim().ifBlank { "ورزشکار" },
            gender = gender,
            age = ageText.toIntOrNull()?.coerceIn(10, 100) ?: 26,
            height = heightText.toDoubleOrNull()?.coerceIn(100.0, 250.0) ?: 178.0,
            currentWeight = currentWeightText.toDoubleOrNull()?.coerceIn(30.0, 250.0) ?: 80.0,
            targetWeight = targetWeightText.toDoubleOrNull()?.coerceIn(30.0, 250.0) ?: 75.0,
            sportId = if (sportAnalysis != null) "custom" else combinedSport.id,
            sportName = sportAnalysis?.sportName ?: combinedSport.name,
            sportType = sportAnalysis?.category ?: combinedSport.type,
            sportMultiplier = finalMult,
            preFuel = sportAnalysis?.preFuel ?: combinedSport.preFuel,
            postFuel = sportAnalysis?.postFuel ?: combinedSport.postFuel,
            alertText = sportAnalysis?.alert ?: combinedSport.alert,
            hybridSport = sportAnalysis?.hybridSport ?: isDualHybrid,
            hybridSummary = sportAnalysis?.hybridSummary.orEmpty().ifBlank { dualSummary },
            workoutDays = orderedDays.ifEmpty { listOf("Saturday", "Monday", "Wednesday") },
            workoutScheduleText = scheduleLabel,
            workoutTimeText = workoutTime,
            workoutAlertTime = NutritionEngine.offsetMinutes(workoutTime, -30),
            workoutIntensityKey = intensityKey,
            workoutIntensityText = intensityText,
            healthConditionKey = conditionKey,
            healthConditionText = conditionText,
            strategy = strategyKey
        )
    }

    val previewPlan = remember(draftProfile) { NutritionEngine.calculateClinicalPlan(draftProfile) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top bar with progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (step > 0 || isEditingExisting) {
                        IconButton(
                            onClick = { if (step > 0) step-- else onCancelEdit?.invoke() },
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "مرحله قبل")
                        }
                    }
                    Text(
                        text = "تشکیل پرونده بالینی (${step + 1}/$totalSteps)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "${((step + 1) * 100) / totalSteps}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (step + 1).toFloat() / totalSteps },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Animated Step Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AnimatedContent(targetState = step, label = "onboarding_step") { currentStep ->
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        when (currentStep) {
                            0 -> StepBiometrics(
                                name = name, onNameChange = { name = it },
                                gender = gender, onGenderChange = { gender = it },
                                ageText = ageText, onAgeChange = { ageText = it.filter { c -> c.isDigit() } },
                                heightText = heightText, onHeightChange = { heightText = it.filter { c -> c.isDigit() } },
                                currentWeightText = currentWeightText,
                                onCurrentWeightChange = { currentWeightText = it.filter { c -> c.isDigit() || c == '.' } },
                                targetWeightText = targetWeightText,
                                onTargetWeightChange = { targetWeightText = it.filter { c -> c.isDigit() || c == '.' } }
                            )
                            1 -> StepSportSelection(
                                selectedSportIds = selectedSportIds,
                                onToggleCatalogSport = { id ->
                                    if (sportAnalysis != null) {
                                        sportAnalysis = null
                                        selectedSportIds = listOf(id)
                                    } else if (id in selectedSportIds) {
                                        if (selectedSportIds.size > 1) {
                                            selectedSportIds = selectedSportIds.filterNot { it == id }
                                        }
                                    } else if (selectedSportIds.size < 2) {
                                        selectedSportIds = selectedSportIds + id
                                    } else {
                                        // Keep latest selection and replace oldest for smooth one-tap switching
                                        selectedSportIds = listOf(selectedSportIds.last(), id)
                                    }
                                },
                                customSports = customSports,
                                isLearningSport = isLearningSport,
                                customSportText = customSportText,
                                onCustomSportTextChange = { customSportText = it },
                                analysis = sportAnalysis,
                                onSelectLearnedSport = { learned ->
                                    sportAnalysis = learned.toSportAnalysis()
                                    customSportText = learned.sportName
                                },
                                onAnalyzeCustom = {
                                    if (customSportText.isNotBlank()) {
                                        if (onLearnCustomSport != null) {
                                            onLearnCustomSport(customSportText) { res ->
                                                sportAnalysis = res
                                                if (res.hybridDays.isNotEmpty()) {
                                                    selectedDays = res.hybridDays.toSet()
                                                }
                                            }
                                        } else {
                                            val res = SportsCatalog.analyzeSportAndMetabolism(customSportText)
                                            sportAnalysis = res
                                            if (res.hybridDays.isNotEmpty()) {
                                                selectedDays = res.hybridDays.toSet()
                                            }
                                        }
                                    }
                                }
                            )
                            2 -> StepSchedule(
                                selectedDays = selectedDays,
                                onToggleDay = { day ->
                                    selectedDays = if (day in selectedDays) selectedDays - day else selectedDays + day
                                },
                                workoutTime = workoutTime,
                                onSelectTime = { workoutTime = it },
                                intensityKey = intensityKey,
                                onSelectIntensity = { intensityKey = it }
                            )
                            3 -> StepHealthAndStrategy(
                                conditionKey = conditionKey,
                                onConditionChange = { conditionKey = it },
                                customConditionText = customConditionText,
                                onCustomConditionChange = { customConditionText = it },
                                strategyKey = strategyKey,
                                onStrategyChange = { strategyKey = it }
                            )
                            4 -> StepClinicalSummary(profile = draftProfile, plan = previewPlan)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Footer CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step-- },
                        modifier = Modifier
                            .height(54.dp)
                            .weight(0.38f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("قبلی")
                    }
                }
                Button(
                    onClick = {
                        if (step < totalSteps - 1) step++ else onComplete(draftProfile)
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .height(54.dp)
                        .weight(if (step > 0) 0.62f else 1f)
                        .testTag(if (step < totalSteps - 1) "onboarding_next_button" else "onboarding_finish_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("در حال صدور برنامه...")
                    } else if (step < totalSteps - 1) {
                        Text("مرحله بعد", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    } else {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("صدور برنامه بالینی", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepBiometrics(
    name: String, onNameChange: (String) -> Unit,
    gender: String, onGenderChange: (String) -> Unit,
    ageText: String, onAgeChange: (String) -> Unit,
    heightText: String, onHeightChange: (String) -> Unit,
    currentWeightText: String, onCurrentWeightChange: (String) -> Unit,
    targetWeightText: String, onTargetWeightChange: (String) -> Unit
) {
    Text("مشخصات فردی و بدنی", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text("برای محاسبه دقیق BMR بر اساس فرمول Mifflin-St Jeor", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        label = { Text("نام ورزشکار") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input"),
        shape = MaterialTheme.shapes.medium
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SelectableOptionCard(
            title = "مرد", selected = gender == "male",
            onClick = { onGenderChange("male") },
            modifier = Modifier.weight(1f).testTag("gender_male_card")
        )
        SelectableOptionCard(
            title = "زن", selected = gender == "female",
            onClick = { onGenderChange("female") },
            modifier = Modifier.weight(1f).testTag("gender_female_card")
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = ageText, onValueChange = onAgeChange, label = { Text("سن (سال)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true, modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.medium
        )
        OutlinedTextField(
            value = heightText, onValueChange = onHeightChange, label = { Text("قد (cm)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true, modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.medium
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = currentWeightText, onValueChange = onCurrentWeightChange, label = { Text("وزن فعلی (kg)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true, modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.medium
        )
        OutlinedTextField(
            value = targetWeightText, onValueChange = onTargetWeightChange, label = { Text("وزن هدف (kg)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true, modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.medium
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepSportSelection(
    selectedSportIds: List<String>,
    onToggleCatalogSport: (String) -> Unit,
    customSports: List<CustomSportEntry>,
    isLearningSport: Boolean,
    customSportText: String,
    onCustomSportTextChange: (String) -> Unit,
    analysis: SportAnalysis?,
    onSelectLearnedSport: (CustomSportEntry) -> Unit,
    onAnalyzeCustom: () -> Unit
) {
    Text("انتخاب ۱ یا ۲ فعالیت ورزشی", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text(
        "می‌توانید هم‌زمان تا ۲ رشته (مثلاً بدنسازی + فوتبال) انتخاب کنید تا ضریب سوخت‌وساز و تغذیه پیش/پس‌تمرین ترکیب شود، یا رشته سفارشی بنویسید.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    if (analysis == null && selectedSportIds.isNotEmpty()) {
        val combined = remember(selectedSportIds) { SportsCatalog.combineSports(selectedSportIds) }
        SportyCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedSportIds.size == 2) "برنامه ترکیبی دوگانه فعال" else "فعالیت انتخاب‌شده",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${selectedSportIds.size}/2",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    selectedSportIds.forEach { id ->
                        val cfg = SportsCatalog.byId(id)
                        FilterChip(
                            selected = true,
                            onClick = { onToggleCatalogSport(id) },
                            label = { Text(SportsCatalog.shortName(cfg)) },
                            trailingIcon = if (selectedSportIds.size > 1) {
                                { Icon(Icons.Rounded.Close, contentDescription = "حذف فعالیت", modifier = Modifier.size(16.dp)) }
                            } else null,
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Text(
                    text = if (selectedSportIds.size == 2) {
                        "ضریب ترکیبی محاسبه‌شده: ${combined.multiplier} (بر اساس شدت هر دو فعالیت)"
                    } else {
                        "برای انتخاب فعالیت دوم (مثلاً فوتبال یا شنا) روی یکی دیگر از کارت‌های زیر بزنید."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    SportsCatalog.catalog.forEach { sport ->
        val selectionIndex = if (analysis == null) selectedSportIds.indexOf(sport.id) else -1
        val isSelected = selectionIndex >= 0
        SelectableOptionCard(
            title = if (isSelected && selectedSportIds.size == 2) "${sport.name} (انتخاب ${selectionIndex + 1})" else sport.name,
            subtitle = "ضریب فعالیت ${sport.multiplier} • ${sport.type}",
            selected = isSelected,
            onClick = { onToggleCatalogSport(sport.id) },
            icon = { Icon(Icons.Rounded.FitnessCenter, contentDescription = null, modifier = Modifier.size(18.dp)) }
        )
    }

    SportyCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("یا رشته سفارشی / ترکیبی خودآموز با Gemini", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
                value = customSportText,
                onValueChange = onCustomSportTextChange,
                placeholder = { Text("مثلاً: ۲ روز باشگاه و ۱ روز شنا، یا اسکواش...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("custom_sport_input"),
                shape = MaterialTheme.shapes.medium
            )
            OutlinedButton(
                onClick = onAnalyzeCustom,
                enabled = customSportText.isNotBlank() && !isLearningSport,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("analyze_sport_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                if (isLearningSport) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("در حال یادگیری از Gemini...")
                } else {
                    Text("تحلیل متابولیک و ذخیره در دانش ثابت")
                }
            }
            if (customSports.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    customSports.forEach { learned ->
                        FilterChip(
                            selected = analysis?.sportName == learned.sportName,
                            onClick = { onSelectLearnedSport(learned) },
                            label = { Text("${learned.sportName} (خودآموز)") },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
            if (analysis != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(analysis.sportName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${analysis.category} • ضریب فعالیت: ${analysis.multiplier}", style = MaterialTheme.typography.bodySmall)
                        if (analysis.hybridSummary.isNotBlank()) {
                            Text("چینش ترکیبی: ${analysis.hybridSummary}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepSchedule(
    selectedDays: Set<String>,
    onToggleDay: (String) -> Unit,
    workoutTime: String,
    onSelectTime: (String) -> Unit,
    intensityKey: String,
    onSelectIntensity: (String) -> Unit
) {
    Text("تقویم و شدت تمرین", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text("وعده‌های پیش‌تمرین و شام ریکاوری بر اساس این ساعت تنظیم می‌شوند.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

    Text("روزهای تمرین هفته", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TehranTime.weekdaysEn.forEach { dayEn ->
            FilterChip(
                selected = dayEn in selectedDays,
                onClick = { onToggleDay(dayEn) },
                label = { Text(TehranTime.weekdayFa(dayEn)) },
                modifier = Modifier.height(48.dp)
            )
        }
    }

    Text("ساعت تقریبی شروع تمرین", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    val times = listOf("07:00", "10:00", "16:30", "18:00", "19:30", "20:30", "21:30")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        times.forEach { t ->
            FilterChip(
                selected = workoutTime == t,
                onClick = { onSelectTime(t) },
                label = { Text(t) },
                modifier = Modifier.height(48.dp)
            )
        }
    }

    Text("شدت و مدت جلسه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    SelectableOptionCard("سبک (۴۰ دقیقه)", "کسر ضریب فعالیت ۰.۱۰-", intensityKey == "light", { onSelectIntensity("light") })
    SelectableOptionCard("استاندارد (۶۰ تا ۷۵ دقیقه)", "ضریب فعالیت پایه علمی", intensityKey == "standard", { onSelectIntensity("standard") })
    SelectableOptionCard("حرفه‌ای و سنگین (۹۰+ دقیقه)", "افزایش ضریب فعالیت ۰.۱۲+", intensityKey == "heavy", { onSelectIntensity("heavy") })
}

@Composable
private fun StepHealthAndStrategy(
    conditionKey: String,
    onConditionChange: (String) -> Unit,
    customConditionText: String,
    onCustomConditionChange: (String) -> Unit,
    strategyKey: String,
    onStrategyChange: (String) -> Unit
) {
    Text("وضعیت سلامت و استراتژی هدف", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text("وعده‌های ۷ روزه به‌طور خودکار با حساسیت‌های غذایی شما فیلتر می‌شوند.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

    val conditions = listOf(
        Triple("none", "کاملاً سالم", "بدون بیماری یا آلرژی غذایی"),
        Triple("lactose", "عدم تحمل لاکتوز", "جایگزینی خودکار لبنیات با شیر بادام و سفیده"),
        Triple("gluten", "حساسیت به گلوتن / سلیاک", "جایگزینی نان، جو و پاستا با برنج و کینوا"),
        Triple("fatty_liver", "کبد چرب", "پروتکل کم‌روغن، بخارپز و بروکلی"),
        Triple("diabetes", "دیابت / کنترل قند خون", "جایگزینی قند سریع با دارچین، کینوا و فیبر بالا"),
        Triple("custom", "مورد اختصاصی دیگر", "پرهیز دلخواه در کل برنامه هفتگی")
    )
    conditions.forEach { (key, title, desc) ->
        SelectableOptionCard(
            title = title, subtitle = desc,
            selected = conditionKey == key,
            onClick = { onConditionChange(key) },
            icon = { Icon(Icons.Rounded.LocalHospital, contentDescription = null, modifier = Modifier.size(18.dp)) }
        )
    }
    if (conditionKey == "custom") {
        OutlinedTextField(
            value = customConditionText,
            onValueChange = onCustomConditionChange,
            label = { Text("نام ماده غذایی یا بیماری") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        )
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text("استراتژی تغذیه (هرم اریک هلمز)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    SelectableOptionCard("چربی‌سوزی بالینی (توصیه‌شده)", "کاهش ۰.۷٪ وزن در هفته با حفظ کامل عضله", strategyKey == "recomp_cut", { onStrategyChange("recomp_cut") })
    SelectableOptionCard("کاهش وزن سریع ایمن", "کاهش ۱٪ وزن در هفته (سقف مجاز علمی)", strategyKey == "fast_loss", { onStrategyChange("fast_loss") })
    SelectableOptionCard("عضله‌سازی تمیز (Lean Bulk)", "افزایش حجم کنترل‌شده بدون چربی اضافی", strategyKey == "lean_bulk", { onStrategyChange("lean_bulk") })
    SelectableOptionCard("تثبیت متابولیک و سلامت", "حفظ وزن فعلی و ریکاوری هورمونی", strategyKey == "health_maintain", { onStrategyChange("health_maintain") })
}

@Composable
private fun StepClinicalSummary(
    profile: UserProfile,
    plan: com.example.domain.ClinicalPlan
) {
    Text("پیش‌نمایش نسخه بالینی شما", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text("تمام اعداد بر اساس ۴ رفرنس علمی محاسبه شده‌اند و با هر ثبت وزن آپدیت می‌شوند.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

    SportyCard {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(plan.strategyTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SummaryStat("BMR پایه", "${plan.bmr} kcal")
                SummaryStat("TDEE کل", "${plan.tdee} kcal")
                SummaryStat("هدف روزانه", "${plan.calories} kcal")
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SummaryStat("پروتئین", "${plan.protein}g")
                SummaryStat("کربوهیدرات", "${plan.carbs}g")
                SummaryStat("چربی سالم", "${plan.fats}g")
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SummaryStat("فیبر روزانه", "${plan.fiberGrams}g")
                SummaryStat("آب هدف", "${plan.waterLiters}L")
                SummaryStat("تخمین هدف", "${plan.estimatedWeeks} هفته")
            }
        }
    }

    SportyCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("رشته: ${profile.sportName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text("روزهای تمرین: ${profile.workoutScheduleText} • ساعت ${profile.workoutTimeText}", style = MaterialTheme.typography.bodySmall)
            Text("وضعیت سلامت: ${profile.healthConditionText}", style = MaterialTheme.typography.bodySmall)
            Text("ریفید: ${plan.refeedProtocol}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SelectableOptionCard(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) { icon() }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "انتخاب شده", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
