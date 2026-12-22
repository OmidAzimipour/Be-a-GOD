package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
data class SportConfig(
    val id: String = "bodybuilding",
    val name: String = "بدنسازی و پرورش اندام",
    val type: String = "hypertrophy",
    val multiplier: Double = 1.55,
    val preFuel: String = "",
    val postFuel: String = "",
    val alert: String = "",
    val hybridSport: Boolean = false,
    val hybridSummary: String = ""
)

data class SportAnalysis(
    val hybridSport: Boolean,
    val sportName: String,
    val category: String,
    val similarTo: String,
    val intensityText: String,
    val multiplier: Double,
    val preFuel: String,
    val postFuel: String,
    val alert: String,
    val hybridSummary: String = "",
    val hybridDays: List<String> = emptyList()
)

data class ClinicalPlan(
    val bmr: Int = 1800,
    val tdee: Int = 2700,
    val calories: Int = 2200,
    val protein: Int = 160,
    val carbs: Int = 220,
    val fats: Int = 65,
    val fiberGrams: Int = 28,
    val waterLiters: Double = 3.0,
    val waterTargetCups: Int = 12,
    val fruitServings: Int = 3,
    val vegServings: Int = 4,
    val proteinPerMeal: Int = 40,
    val bedtimeCaseinGrams: Int = 35,
    val mealSpacingHours: Double = 3.5,
    val electrolyteAdvice: String = "",
    val strategyTitle: String = "",
    val diffKg: Double = 0.0,
    val estimatedWeeks: Int = 12,
    val weeklyRateKg: Double = 0.5,
    val refeedProtocol: String = "",
    val dietBreakProtocol: String = "",
    val protocol: SportConfig = SportConfig()
)

data class DailyMeal(
    val id: String,
    val name: String,
    val time: String,
    val alert: String,
    val pRatio: Double,
    val cRatio: Double,
    val fRatio: Double,
    val calRatio: Double,
    val desc: String,
    val isWorkoutMeal: Boolean = false
)

data class HealthScoreBreakdown(
    val nutritionScore: Int = 16,
    val hydrationScore: Int = 10,
    val recoveryScore: Int = 21,
    val consistencyScore: Int = 20,
    val overallScore: Int = 67
)

data class DayAdherence(
    val offset: Int,
    val date: String,
    val weekday: String,
    val weekdayFa: String,
    val label: String,
    val dayMeals: List<DailyMeal>,
    val totalMeals: Int,
    val eaten: List<String>,
    val water: Int,
    val waterTarget: Int,
    val mealPct: Int,
    val waterPct: Int,
    val overallPct: Int
)

data class AdherenceStats(
    val totalMealsPlanned: Int,
    val totalMealsEaten: Int,
    val totalWaterLogged: Int,
    val totalWaterTarget: Int,
    val mealAdherence: Int,
    val waterAdherence: Int,
    val overallAdherence: Int,
    val feedback: String,
    val monthAdjustmentAdvice: String
)

data class SwapOption(
    val name: String,
    val note: String
)

data class SwapEntry(
    val key: String,
    val keywords: List<String>,
    val name: String,
    val macros: String,
    val swaps: List<SwapOption>
)

data class GroceryItem(
    val key: String,
    val category: String,
    val title: String,
    val quantity: String
)

data class ScheduleUpdateResult(
    val weekdayEn: String,
    val weekdayFa: String,
    val sportName: String,
    val timeStr: String,
    val alertStr: String,
    val replyText: String
)

// --- Firestore Persisted Models ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val name: String = "ورزشکار",
    val gender: String = "male",
    val age: Int = 26,
    val height: Double = 178.0,
    val currentWeight: Double = 80.0,
    val targetWeight: Double = 75.0,
    val sportId: String = "bodybuilding",
    val sportName: String = "بدنسازی و پرورش اندام",
    val sportType: String = "hypertrophy",
    val sportMultiplier: Double = 1.55,
    val preFuel: String = "",
    val postFuel: String = "",
    val alertText: String = "",
    val hybridSport: Boolean = false,
    val hybridSummary: String = "",
    val workoutDays: List<String> = listOf("Saturday", "Monday", "Wednesday"),
    val workoutScheduleText: String = "روزهای زوج (شنبه، دوشنبه، چهارشنبه)",
    val workoutTimeText: String = "20:30",
    val workoutAlertTime: String = "20:00",
    val workoutIntensityKey: String = "standard",
    val workoutIntensityText: String = "استاندارد ۶۰ تا ۷۵ دقیقه (فشار متوسط)",
    val healthConditionKey: String = "none",
    val healthConditionText: String = "کاملاً سالم (بدون بیماری یا حساسیت)",
    val strategy: String = "recomp_cut",
    val darkTheme: Boolean = true,
    val coachMode: Boolean = false,
    val coachUid: String = "",
    val calorieOffset: Int = 0,
    val proteinOffset: Int = 0,
    val carbsOffset: Int = 0,
    val fatsOffset: Int = 0,
    val mealSimplificationNote: String = "",
    val lastCalibrationDate: String = "",
    val lastCalibrationSummary: String = "",
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toSportConfig(): SportConfig = SportConfig(
        id = sportId,
        name = sportName,
        type = sportType,
        multiplier = sportMultiplier,
        preFuel = preFuel,
        postFuel = postFuel,
        alert = alertText,
        hybridSport = hybridSport,
        hybridSummary = hybridSummary
    )
}

@Keep
@IgnoreExtraProperties
data class DailyLog(
    val userId: String = "",
    val date: String = "",
    val water: Int = 0,
    val eaten: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WeightEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val weight: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroceryState(
    val userId: String = "",
    val itemKey: String = "",
    val checked: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val source: String = "user",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoachLink(
    @DocumentId val id: String = "",
    val coachUid: String = "",
    val athleteUid: String = "",
    val athleteName: String = "",
    val sportName: String = "",
    val currentWeight: Double = 0.0,
    val targetWeight: Double = 0.0,
    val targetCalories: Int = 2200,
    val targetProtein: Int = 160,
    val targetWaterCups: Int = 12,
    val todayEatenCount: Int = 0,
    val todayWater: Int = 0,
    val healthScore: Int = 0,
    val nutritionScore: Int = 0,
    val hydrationScore: Int = 0,
    val recoveryScore: Int = 0,
    val consistencyScore: Int = 0,
    val workoutScheduleText: String = "",
    val healthConditionText: String = "",
    val lastCoachMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomSportEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sportKey: String = "",
    val sportName: String = "",
    val category: String = "",
    val multiplier: Double = 1.55,
    val preFuel: String = "",
    val postFuel: String = "",
    val alert: String = "",
    val hybridSport: Boolean = false,
    val hybridSummary: String = "",
    val keywords: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toSportAnalysis(): SportAnalysis = SportAnalysis(
        hybridSport = hybridSport,
        sportName = sportName,
        category = category,
        similarTo = "دانش خودآموز AI (ذخیره‌شده در حافظه ابری)",
        intensityText = "ضریب متابولیک $multiplier",
        multiplier = multiplier,
        preFuel = preFuel,
        postFuel = postFuel,
        alert = alert,
        hybridSummary = hybridSummary
    )
}

@Keep
@IgnoreExtraProperties
data class CustomSwapEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val swapKey: String = "",
    val name: String = "",
    val macros: String = "",
    val keywords: List<String> = emptyList(),
    val swapNames: List<String> = emptyList(),
    val swapNotes: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toSwapEntry(): SwapEntry = SwapEntry(
        key = swapKey.ifBlank { id },
        keywords = keywords.ifEmpty { listOf(name) },
        name = name,
        macros = macros,
        swaps = swapNames.mapIndexed { idx, sName ->
            SwapOption(name = sName, note = swapNotes.getOrElse(idx) { "جایگزین هم‌ارزش ماکرو" })
        }
    )
}

@Keep
@IgnoreExtraProperties
data class UserFeedback(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetType: String = "swap",
    val targetKey: String = "",
    val label: String = "",
    val sentiment: String = "like",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CalibrationRecommendation(
    val source: String,
    val summary: String,
    val weightTrendText: String,
    val calorieDelta: Int,
    val proteinDelta: Int,
    val carbsDelta: Int,
    val fatsDelta: Int,
    val mealSimplification: String,
    val hydrationAdvice: String,
    val missedMealPattern: String
)

@Keep
@IgnoreExtraProperties
data class RemoteAppConfig(
    val bannerEnabled: Boolean = false,
    val bannerTitle: String = "",
    val bannerMessage: String = "",
    val scienceTipTitle: String = "",
    val scienceTipBody: String = "",
    val latestVersionCode: Int = 1,
    val latestVersionName: String = "1.0",
    val updateNotes: String = "",
    val playStoreUrl: String = ""
)


