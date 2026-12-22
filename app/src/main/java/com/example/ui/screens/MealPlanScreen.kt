package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.domain.DailyMeal
import com.example.domain.IngredientSwapper
import com.example.domain.SwapEntry
import com.example.domain.TehranTime
import com.example.domain.WeeklyMeals
import com.example.ui.MainUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.SportyCard
import com.example.ui.components.SwapIngredientModal
import com.example.ui.theme.AmberEnergy
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.RoseProtein
import com.example.ui.theme.VioletRecovery
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MealPlanScreen(
    state: MainUiState,
    onToggleMeal: (String, String) -> Unit,
    onToggleGrocery: (String) -> Unit,
    getFeedback: (String, String) -> String?,
    onToggleFeedback: (String, String, String, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = meals, 1 = grocery
    var selectedWeekday by remember(state.todayWeekdayEn) { mutableStateOf(state.todayWeekdayEn) }
    var activeSwapEntry by remember { mutableStateOf<SwapEntry?>(null) }

    val selectedDayMeals = remember(state.profile, selectedWeekday) {
        WeeklyMeals.getDailyMealsForUser(state.profile, selectedWeekday)
    }
    val isTodaySelected = selectedWeekday == state.todayWeekdayEn
    val isWorkoutDay = state.profile.sportId != "desk_sedentary" && selectedWeekday in state.profile.workoutDays

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("meal_plan_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader(
                title = if (selectedTab == 0) "برنامه غذایی ۷ روزه" else "لیست خرید هفتگی",
                subtitle = if (selectedTab == 0) {
                    "فیلتر خودکار: ${state.profile.healthConditionText}"
                } else {
                    "مقادیر دقیق بر اساس وزن فعلی شما (${state.profile.currentWeight} کیلوگرم)"
                }
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Rounded.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_meals_segment")
                ) { Text("برنامه غذایی") }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_grocery_segment")
                ) { Text("لیست خرید") }
            }
        }

        if (selectedTab == 0) {
            // 7-Day Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TehranTime.weekdaysEn.forEach { dayEn ->
                    val label = if (dayEn == state.todayWeekdayEn) {
                        "${TehranTime.weekdayFa(dayEn)} (امروز)"
                    } else {
                        TehranTime.weekdayFa(dayEn)
                    }
                    FilterChip(
                        selected = selectedWeekday == dayEn,
                        onClick = { selectedWeekday = dayEn },
                        label = { Text(label) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isWorkoutDay) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.FitnessCenter,
                                contentDescription = null,
                                tint = if (isWorkoutDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isWorkoutDay) {
                                    "روز تمرین • ساعت ${state.profile.workoutTimeText} (وعده پیش و پس‌تمرین کالیبره شده)"
                                } else {
                                    "روز استراحت و ریکاوری فعال (توزیع متوازن کالری)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (state.profile.mealSimplificationNote.isNotBlank()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "تطبیق هفتگی: ${state.profile.mealSimplificationNote}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                items(selectedDayMeals, key = { "${selectedWeekday}_${it.id}" }) { meal ->
                    val isEaten = isTodaySelected && meal.id in state.todayLog.eaten
                    val swapEntries = remember(meal.desc, state.allSwapEntries) {
                        val norm = com.example.domain.SportsCatalog.normalizeFa(meal.desc)
                        state.allSwapEntries.filter { entry ->
                            entry.keywords.any { kw -> com.example.domain.SportsCatalog.normalizeFa(kw) in norm }
                        }.distinctBy { it.key }.take(5)
                    }
                    MealCard(
                        meal = meal,
                        calories = (state.clinicalPlan.calories * meal.calRatio).roundToInt(),
                        protein = (state.clinicalPlan.protein * meal.pRatio).roundToInt(),
                        carbs = (state.clinicalPlan.carbs * meal.cRatio).roundToInt(),
                        fats = (state.clinicalPlan.fats * meal.fRatio).roundToInt(),
                        isEaten = isEaten,
                        canCheckOff = isTodaySelected,
                        swapEntries = swapEntries,
                        onCheckOff = { onToggleMeal(state.todayDate, meal.id) },
                        onSwapClick = { activeSwapEntry = it }
                    )
                }
            }
        } else {
            GroceryChecklistContent(
                state = state,
                onToggleGrocery = onToggleGrocery
            )
        }
    }

    activeSwapEntry?.let { entry ->
        SwapIngredientModal(
            entry = entry,
            getFeedback = { label -> getFeedback("swap", label) },
            onFeedback = { label, sentiment -> onToggleFeedback("swap", label, label, sentiment) },
            onDismiss = { activeSwapEntry = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MealCard(
    meal: DailyMeal,
    calories: Int,
    protein: Int,
    carbs: Int,
    fats: Int,
    isEaten: Boolean,
    canCheckOff: Boolean,
    swapEntries: List<SwapEntry>,
    onCheckOff: () -> Unit,
    onSwapClick: (SwapEntry) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("meal_card_${meal.id}"),
        shape = MaterialTheme.shapes.large,
        color = if (isEaten) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isEaten) 1.5.dp else 1.dp,
            color = if (isEaten) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (meal.isWorkoutMeal) AmberEnergy.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = meal.time,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (meal.isWorkoutMeal) AmberEnergy else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (meal.isWorkoutMeal) {
                            Text(
                                text = "وعده کلیدی تمرین",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberEnergy,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = meal.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (isEaten) TextDecoration.LineThrough else TextDecoration.None
                    )
                }

                if (canCheckOff) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onCheckOff)
                            .testTag("meal_check_${meal.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isEaten) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (isEaten) "لغو ثبت وعده" else "ثبت خوردن وعده",
                            tint = if (isEaten) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            Text(
                text = meal.desc,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Macro Pills
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MacroMiniPill("$calories kcal", AmberEnergy)
                MacroMiniPill("P ${protein}g", RoseProtein)
                MacroMiniPill("C ${carbs}g", EmeraldPrimary)
                MacroMiniPill("F ${fats}g", VioletRecovery)
            }

            // One-tap Smart Swap chips
            if (swapEntries.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    swapEntries.forEach { entry ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSwapClick(entry) }
                                .testTag("swap_chip_${entry.key}"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.SwapHoriz,
                                    contentDescription = "جایگزین سریع ${entry.name}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "جایگزین ${entry.keywords.first()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroMiniPill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun GroceryChecklistContent(
    state: MainUiState,
    onToggleGrocery: (String) -> Unit
) {
    val grouped = remember(state.groceryItems) { state.groceryItems.groupBy { it.category } }
    val doneCount = state.groceryItems.count { state.groceryStates[it.key] == true }
    val totalCount = state.groceryItems.size.coerceAtLeast(1)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("grocery_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SportyCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("پیشرفت خرید هفتگی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "$doneCount از $totalCount مورد",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { doneCount.toFloat() / totalCount },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
            }
        }

        grouped.forEach { (category, items) ->
            item(key = "header_$category") {
                Text(
                    text = category,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(items, key = { it.key }) { item ->
                val checked = state.groceryStates[item.key] == true
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onToggleGrocery(item.key) }
                        .testTag("grocery_item_${item.key}"),
                    shape = MaterialTheme.shapes.medium,
                    color = if (checked) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleGrocery(item.key) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Text(
                                text = item.quantity,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
