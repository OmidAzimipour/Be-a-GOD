package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.MainUiState
import com.example.ui.components.HealthScoreGauge
import com.example.ui.components.MacroProgressBar
import com.example.ui.components.NextEventCountdownCard
import com.example.ui.components.SportyCard
import com.example.ui.components.WaterBottleWidget
import com.example.ui.theme.AmberEnergy
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.RoseProtein
import com.example.ui.theme.VioletRecovery
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    state: MainUiState,
    onToggleTheme: () -> Unit,
    onAddWater: () -> Unit,
    onRemoveWater: () -> Unit,
    onResetWater: () -> Unit,
    onNavigateToMeals: () -> Unit,
    onNavigateToDoctor: () -> Unit,
    onNavigateToSwap: () -> Unit
) {
    val plan = state.clinicalPlan
    val eatenMeals = state.todayMeals.filter { it.id in state.todayLog.eaten }
    val consumedCal = eatenMeals.sumOf { (plan.calories * it.calRatio).roundToInt() }
    val consumedProtein = eatenMeals.sumOf { (plan.protein * it.pRatio).roundToInt() }
    val consumedCarbs = eatenMeals.sumOf { (plan.carbs * it.cRatio).roundToInt() }
    val consumedFats = eatenMeals.sumOf { (plan.fats * it.fRatio).roundToInt() }
    val consumedFiber = ((plan.fiberGrams * eatenMeals.size.toDouble()) / state.todayMeals.size.coerceAtLeast(1)).roundToInt()
    val isWorkoutToday = state.profile.sportId != "desk_sedentary" && state.todayWeekdayEn in state.profile.workoutDays

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Greeting
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "سلام، ${state.profile.name}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${state.todayWeekdayFa}  •  ${state.todayDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isWorkoutToday) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = if (isWorkoutToday) "روز تمرین" else "روز استراحت",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isWorkoutToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (state.darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (state.darkTheme) "تغییر به تم روشن" else "تغییر به تم تاریک",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Live Cloud Announcement & Safe Google Play Update Notice (from appConfig/global)
        val remote = state.remoteConfig
        if (remote != null && remote.latestVersionCode > BuildConfig.VERSION_CODE) {
            item {
                val context = LocalContext.current
                val safePlayUrl = remote.playStoreUrl.takeIf { it.startsWith("https://play.google.com/") }
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("remote_update_banner"),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                "نسخه جدید GODgym (${remote.latestVersionName}) منتشر شد",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (remote.updateNotes.isNotBlank()) {
                            Text(remote.updateNotes, style = MaterialTheme.typography.bodySmall)
                        }
                        if (safePlayUrl != null) {
                            Button(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safePlayUrl)))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("به‌روزرسانی امن از Google Play")
                            }
                        }
                    }
                }
            }
        }
        if (remote != null && remote.bannerEnabled && remote.bannerMessage.isNotBlank()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("remote_announcement_banner"),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (remote.bannerTitle.isNotBlank()) {
                                Text(remote.bannerTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(remote.bannerMessage, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Next Meal / Workout Countdown
        item {
            NextEventCountdownCard(
                meals = state.todayMeals,
                eatenIds = state.todayLog.eaten,
                isWorkoutDay = isWorkoutToday,
                workoutTime = state.profile.workoutTimeText
            )
        }

        // Health Score Circular Gauge
        item {
            HealthScoreGauge(score = state.healthScore)
        }

        // Live Calories & Macro Telemetry
        item {
            SportyCard(modifier = Modifier.testTag("macro_progress_card")) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = AmberEnergy)
                            Text("انرژی و ماکروهای امروز", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(
                                text = "${eatenMeals.size}/${state.todayMeals.size} وعده",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    MacroProgressBar("کالری کل", consumedCal, plan.calories, "kcal", AmberEnergy)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MacroProgressBar("پروتئین", consumedProtein, plan.protein, "g", RoseProtein, Modifier.weight(1f))
                        MacroProgressBar("کربوهیدرات", consumedCarbs, plan.carbs, "g", EmeraldPrimary, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MacroProgressBar("چربی سالم", consumedFats, plan.fats, "g", VioletRecovery, Modifier.weight(1f))
                        MacroProgressBar("فیبر (هلمز)", consumedFiber, plan.fiberGrams, "g", Color(0xFF14B8A6), Modifier.weight(1f))
                    }
                }
            }
        }

        // Animated Water Bottle Tracker
        item {
            WaterBottleWidget(
                currentCups = state.todayLog.water,
                targetCups = plan.waterTargetCups,
                targetLiters = plan.waterLiters,
                onAdd = onAddWater,
                onRemove = onRemoveWater,
                onReset = onResetWater
            )
        }

        // Quick Actions Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.Restaurant,
                    label = "ثبت وعده‌ها",
                    color = EmeraldPrimary,
                    onClick = onNavigateToMeals,
                    modifier = Modifier.weight(1f).testTag("quick_meals_tile")
                )
                QuickActionTile(
                    icon = Icons.Rounded.SwapHoriz,
                    label = "جایگزین سریع",
                    color = AmberEnergy,
                    onClick = onNavigateToSwap,
                    modifier = Modifier.weight(1f).testTag("quick_swap_tile")
                )
                QuickActionTile(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "پزشک هوشمند",
                    color = VioletRecovery,
                    onClick = onNavigateToDoctor,
                    modifier = Modifier.weight(1f).testTag("quick_doctor_tile")
                )
            }
        }

        // Daily Eric Helms Science Tip Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(AmberEnergy.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.TipsAndUpdates, contentDescription = "نکته علمی روز", tint = AmberEnergy)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "نکته علمی روز • ${state.dailyTip.first}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = state.dailyTip.second,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Sport badge info
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(state.profile.sportName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${plan.electrolyteAdvice}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(84.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(19.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
