package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object TehranTime {
    private val tz: TimeZone = TimeZone.getTimeZone("Asia/Tehran")

    val weekdaysEn = listOf(
        "Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday"
    )

    val weekdayMapFa = mapOf(
        "Saturday" to "شنبه",
        "Sunday" to "یکشنبه",
        "Monday" to "دوشنبه",
        "Tuesday" to "سه‌شنبه",
        "Wednesday" to "چهارشنبه",
        "Thursday" to "پنج‌شنبه",
        "Friday" to "جمعه"
    )

    fun dateString(offsetDays: Int = 0): String {
        val cal = Calendar.getInstance(tz)
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        df.timeZone = tz
        return df.format(cal.time)
    }

    fun timeString(): String {
        val tf = SimpleDateFormat("HH:mm", Locale.US)
        tf.timeZone = tz
        return tf.format(Date())
    }

    fun weekdayEn(offsetDays: Int = 0): String {
        val cal = Calendar.getInstance(tz)
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        val wf = SimpleDateFormat("EEEE", Locale.US)
        wf.timeZone = tz
        return wf.format(cal.time)
    }

    fun weekdayFa(en: String): String = weekdayMapFa[en] ?: en

    fun currentMinutesOfDay(): Int {
        val cal = Calendar.getInstance(tz)
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }
}

object NutritionEngine {

    /**
     * Exact multi-authority sports nutrition calculation synthesized from:
     * 1. Dr. Eric Helms (Muscle & Strength Nutrition Pyramid, 2nd Ed)
     * 2. Prof. Ronald Maughan (IOC Sports Nutrition Vol XIX)
     * 3. Dr. Bill Campbell & Marie Spano (NSCA's Guide)
     * 4. Dr. Dan Benardot (Nutrition for Serious Athletes - LEAP)
     */
    fun calculateClinicalPlan(profile: UserProfile): ClinicalPlan {
        val proto = profile.toSportConfig()
        val currentWeight = profile.currentWeight.coerceIn(30.0, 250.0)
        val targetWeight = profile.targetWeight.coerceIn(30.0, 250.0)
        val height = profile.height.coerceIn(100.0, 250.0)
        val age = profile.age.coerceIn(10, 100)

        // 1. Mifflin-St Jeor BMR
        var bmr = (10.0 * currentWeight) + (6.25 * height) - (5.0 * age)
        bmr += if (profile.gender == "male") 5.0 else -161.0

        // 2. Activity Multiplier & TDEE
        val actMultiplier = proto.multiplier.coerceIn(1.15, 2.2)
        val tdee = (bmr * actMultiplier).roundToInt()

        // 3. Strategy Adjustments (Helms & Benardot)
        var targetCalories = tdee
        val diff = ((targetWeight - currentWeight) * 10.0).roundToInt() / 10.0
        var weeklyRateKg = 0.0
        var estimatedWeeks = 0
        val strategyTitle: String
        val refeedProtocol: String
        val dietBreakProtocol: String

        when (profile.strategy) {
            "recomp_cut" -> {
                weeklyRateKg = ((currentWeight * 0.007) * 100.0).roundToInt() / 100.0
                val dailyDeficit = ((weeklyRateKg * 7700.0) / 7.0).roundToInt()
                targetCalories = max(1350, tdee - dailyDeficit)
                estimatedWeeks = max(1, (abs(diff) / max(0.1, weeklyRateKg)).roundToInt())
                strategyTitle = "چربی‌سوزی بالینی هلمز و NSCA (کاهش ${weeklyRateKg}kg/هفته با حفظ عضله)"
                refeedProtocol = "۱ تا ۲ روز ریفید کربوهیدرات در هفته (رساندن کالری به سطح نگهداری جهت شارژ لپتین و گلیکوژن)"
                dietBreakProtocol = "هر ۶ تا ۸ هفته رژیم، ۱ هفته استراحت در کالری نگهداری (Diet Break)"
            }
            "fast_loss" -> {
                weeklyRateKg = ((currentWeight * 0.010) * 100.0).roundToInt() / 100.0
                val dailyDeficit = ((weeklyRateKg * 7700.0) / 7.0).roundToInt()
                targetCalories = max(1250, tdee - dailyDeficit)
                estimatedWeeks = max(1, (abs(diff) / max(0.1, weeklyRateKg)).roundToInt())
                strategyTitle = "کاهش وزن حداکثری ایمن هلمز (${weeklyRateKg}kg/هفته — سقف مجاز)"
                refeedProtocol = "۲ روز متوالی ریفید کربوهیدرات در هفته جهت بازیابی توان تمرینی"
                dietBreakProtocol = "هر ۵ تا ۶ هفته رژیم، ۱ هفته کامل دایت‌بریک در سطح نگهداری الزامی است"
            }
            "lean_bulk" -> {
                val monthlyRateKg = ((currentWeight * 0.010) * 100.0).roundToInt() / 100.0
                weeklyRateKg = ((monthlyRateKg / 4.0) * 100.0).roundToInt() / 100.0
                val dailySurplus = ((weeklyRateKg * 7700.0) / 7.0).roundToInt().coerceIn(180, 350)
                targetCalories = tdee + dailySurplus
                estimatedWeeks = max(1, (abs(diff) / max(0.1, weeklyRateKg)).roundToInt())
                strategyTitle = "عضله‌سازی و افزایش حجم تمیز هلمز و NSCA"
                refeedProtocol = "بدون نیاز به ریفید (به دلیل مازاد انرژی پیوسته)"
                dietBreakProtocol = "در صورت اشتهای کاذب یا خستگی، ۱ هفته کالری نگهداری"
            }
            else -> {
                strategyTitle = "تثبیت متابولیک، ریکاوری هورمونی و ارتقای فرم بدنی"
                refeedProtocol = "بدون نیاز به ریفید (سطح انرژی پایدار در نگهداری)"
                dietBreakProtocol = "بدون نیاز به دایت‌بریک"
                targetCalories = tdee
            }
        }

        // 4. Protein (Cutting: 2.3 g/kg | Gaining & Maintenance: 1.8 g/kg)
        val pRatio = if (profile.strategy == "recomp_cut" || profile.strategy == "fast_loss") 2.3 else 1.8
        val proteinGrams = (currentWeight * pRatio).roundToInt()
        val proteinCalories = proteinGrams * 4
        val proteinPerMeal = (proteinGrams / 4.0).roundToInt()

        // 5. Fat (Hormone Floor 0.5 g/kg)
        val fatPct = if (profile.strategy == "lean_bulk") 0.25 else 0.20
        var fatCalories = targetCalories * fatPct
        var fatGrams = (fatCalories / 9.0).roundToInt()
        val minFatGrams = (currentWeight * 0.5).roundToInt()
        if (fatGrams < minFatGrams) {
            fatGrams = minFatGrams
            fatCalories = fatGrams * 9.0
        }

        // 6. Carbs (Floor 1.0 g/kg)
        var carbCalories = targetCalories - (proteinCalories + fatCalories)
        var carbGrams = (carbCalories / 4.0).roundToInt()
        val minCarbGrams = (currentWeight * 1.0).roundToInt()
        if (carbGrams < minCarbGrams) {
            carbGrams = minCarbGrams
            carbCalories = carbGrams * 4.0
            targetCalories = (proteinCalories + fatCalories + carbCalories).roundToInt()
        }

        // 6b. Apply persisted Auto-Calibration offsets with clinical safety floors
        val calibratedProtein = (proteinGrams + profile.proteinOffset.coerceIn(-60, 60)).coerceAtLeast(40)
        val calibratedCarbs = (carbGrams + profile.carbsOffset.coerceIn(-120, 120)).coerceAtLeast(minCarbGrams)
        val calibratedFats = (fatGrams + profile.fatsOffset.coerceIn(-40, 40)).coerceAtLeast(minFatGrams)
        val offsetCalories = (targetCalories + profile.calorieOffset.coerceIn(-600, 600)).coerceAtLeast(1200)
        val macroSumCalories = (calibratedProtein * 4) + (calibratedCarbs * 4) + (calibratedFats * 9)
        targetCalories = if (profile.calorieOffset != 0) offsetCalories else max(1200, macroSumCalories)

        // 7. Fiber (Helms 12g / 1000 kcal, clamped 20..55)
        val fiberGrams = ((targetCalories / 1000.0) * 12.0).roundToInt().coerceIn(20, 55)

        // 8. Water (Helms 1L / 23kg)
        val waterLiters = ((currentWeight / 23.0) * 10.0).roundToInt() / 10.0
        val waterTargetCups = (waterLiters / 0.25).roundToInt().coerceIn(8, 18)

        // 9. Fruits & Veggies
        val isDieting = profile.strategy == "recomp_cut" || profile.strategy == "fast_loss"
        val fruitServings = ((targetCalories / 1000.0) * (if (isDieting) 2.0 else 1.5)).roundToInt()
        val vegServings = ((targetCalories / 1000.0) * (if (isDieting) 3.0 else 1.5)).roundToInt()

        return ClinicalPlan(
            bmr = bmr.roundToInt(),
            tdee = tdee,
            calories = targetCalories,
            protein = calibratedProtein,
            carbs = calibratedCarbs,
            fats = calibratedFats,
            fiberGrams = fiberGrams,
            waterLiters = waterLiters,
            waterTargetCups = waterTargetCups,
            fruitServings = fruitServings,
            vegServings = vegServings,
            proteinPerMeal = proteinPerMeal,
            bedtimeCaseinGrams = 35,
            mealSpacingHours = 3.5,
            electrolyteAdvice = "در روزهای تمرین، ۵۰۰ میلی‌لیتر آب با یک پر نمک دریا و لیمو قبل تمرین بنوشید (پروتکل الکترولیت IOC).",
            strategyTitle = strategyTitle,
            diffKg = diff,
            estimatedWeeks = estimatedWeeks,
            weeklyRateKg = weeklyRateKg,
            refeedProtocol = refeedProtocol,
            dietBreakProtocol = dietBreakProtocol,
            protocol = proto
        )
    }

    fun calculateHealthScore(
        profile: UserProfile,
        plan: ClinicalPlan,
        eatenCount: Int,
        waterCups: Int
    ): HealthScoreBreakdown {
        val nutritionScore = when {
            eatenCount >= 4 -> 25
            eatenCount == 3 -> 22
            eatenCount == 2 -> 19
            eatenCount == 1 -> 15
            else -> 12
        }
        val waterTarget = max(1, plan.waterTargetCups)
        val hydrationScore = ((waterCups.toDouble() / waterTarget) * 25.0).roundToInt().coerceIn(5, 25)

        var recoveryScore = 21
        if (profile.workoutScheduleText.isNotBlank()) recoveryScore += 2
        if (profile.healthConditionKey.isNotBlank() && profile.healthConditionKey != "none") {
            recoveryScore = 24
        }
        recoveryScore = min(25, recoveryScore)

        val consistencyScore = when {
            eatenCount > 0 && waterCups > 0 -> 25
            eatenCount > 0 || waterCups > 0 -> 22
            else -> 18
        }

        val overall = (nutritionScore + hydrationScore + recoveryScore + consistencyScore).coerceIn(25, 100)
        return HealthScoreBreakdown(
            nutritionScore = nutritionScore,
            hydrationScore = hydrationScore,
            recoveryScore = recoveryScore,
            consistencyScore = consistencyScore,
            overallScore = overall
        )
    }

    fun getPast7DaysList(
        profile: UserProfile,
        plan: ClinicalPlan,
        logsByDate: Map<String, DailyLog>
    ): List<DayAdherence> {
        return (0..6).map { offset ->
            val dateStr = TehranTime.dateString(-offset)
            val enWk = TehranTime.weekdayEn(-offset)
            val faWk = TehranTime.weekdayFa(enWk)
            val dayMeals = WeeklyMeals.getDailyMealsForUser(profile, enWk)
            val totalMeals = dayMeals.size
            val log = logsByDate[dateStr]
            val eaten = log?.eaten ?: emptyList()
            val water = log?.water ?: 0
            val waterTarget = plan.waterTargetCups
            val mealPct = if (totalMeals > 0) ((eaten.size.toDouble() / totalMeals) * 100.0).roundToInt() else 0
            val waterPct = ((min(waterTarget, water).toDouble() / max(1, waterTarget)) * 100.0).roundToInt()
            val overallPct = (mealPct * 0.7 + waterPct * 0.3).roundToInt()
            val label = when (offset) {
                0 -> "امروز ($faWk)"
                1 -> "دیروز ($faWk)"
                else -> "$faWk (${dateStr.takeLast(5)})"
            }
            DayAdherence(
                offset = offset,
                date = dateStr,
                weekday = enWk,
                weekdayFa = faWk,
                label = label,
                dayMeals = dayMeals,
                totalMeals = totalMeals,
                eaten = eaten,
                water = water,
                waterTarget = waterTarget,
                mealPct = mealPct,
                waterPct = waterPct,
                overallPct = overallPct
            )
        }
    }

    fun calculate7DayAdherence(days: List<DayAdherence>): AdherenceStats {
        var totalMealsPlanned = 0
        var totalMealsEaten = 0
        var totalWaterLogged = 0
        var totalWaterTarget = 0

        for (d in days) {
            totalMealsPlanned += d.totalMeals
            totalMealsEaten += d.eaten.size
            totalWaterLogged += d.water
            totalWaterTarget += d.waterTarget
        }

        val mealAdh = if (totalMealsPlanned > 0) ((totalMealsEaten.toDouble() / totalMealsPlanned) * 100.0).roundToInt() else 0
        val waterAdh = if (totalWaterTarget > 0) ((totalWaterLogged.toDouble() / totalWaterTarget) * 100.0).roundToInt() else 0
        val overallAdh = (mealAdh * 0.7 + waterAdh * 0.3).roundToInt()

        val (feedback, advice) = when {
            overallAdh >= 85 -> Pair(
                "پایداری عالی و کم‌نظیر! پایبندی شما به وعده‌ها و آب‌رسانی در بالاترین سطح استاندارد المپیک است.",
                "با توجه به استمرار بالای ۸۵٪، سیستم برای ماه آینده وارد فاز پیشرفته‌تر خواهد شد (ریفیدهای برنامه‌ریزی‌شده و پیشروی سریع‌تر)."
            )
            overallAdh >= 65 -> Pair(
                "پایداری خوب و رو به رشد! بیشتر وعده‌ها رعایت شده‌اند، با کمی مداومت در آب‌رسانی به نمره ۱۰۰ می‌رسید.",
                "برای ماه آینده، حفظ کالری فعلی و آماده‌سازی قبلی غذاها (Meal Prep) توصیه می‌شود تا هیچ وعده‌ای جا نماند."
            )
            else -> Pair(
                "نیاز به پایداری بیشتر (Adherence): طبق هرم اریک هلمز، هیچ رژیمی بدون استمرار کارایی ندارد.",
                "با توجه به تاریخچه هفتگی، برای ماه آینده ترکیب وعده‌ها منعطف‌تر تنظیم می‌شود (مثلاً ۴ وعده به جای ۵ وعده) تا اجرای رژیم ساده‌تر شود."
            )
        }

        return AdherenceStats(
            totalMealsPlanned = totalMealsPlanned,
            totalMealsEaten = totalMealsEaten,
            totalWaterLogged = totalWaterLogged,
            totalWaterTarget = totalWaterTarget,
            mealAdherence = mealAdh,
            waterAdherence = waterAdh,
            overallAdherence = overallAdh,
            feedback = feedback,
            monthAdjustmentAdvice = advice
        )
    }

    fun generateGroceryItems(weightKg: Double): List<GroceryItem> {
        val chickenKg = String.format(Locale.US, "%.1f", max(2.0, weightKg * 0.032))
        return listOf(
            GroceryItem("chicken", "پروتئین و گوشت", "فیله یا سینه مرغ پاک‌شده", "$chickenKg کیلوگرم"),
            GroceryItem("eggs", "پروتئین و گوشت", "تخم‌مرغ تازه", "۱ شانه (۳۰ عدد)"),
            GroceryItem("fish", "پروتئین و گوشت", "ماهی قزل‌آلا یا تن در آب‌نمک", "۵۰۰ گرم / ۲ تا ۳ قوطی"),
            GroceryItem("cottage", "پروتئین و گوشت", "پنیر کوتاژ یا ماست ایسلندی", "۴ بسته"),
            GroceryItem("rice", "کربوهیدرات و انرژی تمرین", "برنج ایرانی یا باسماتی", "۲ کیلوگرم"),
            GroceryItem("potato", "کربوهیدرات و انرژی تمرین", "سیب‌زمینی زرد تازه", "۲.۵ کیلوگرم"),
            GroceryItem("bread", "کربوهیدرات و انرژی تمرین", "نان جو سبوس‌دار یا سنگک", "۴ تا ۵ عدد"),
            GroceryItem("oats", "کربوهیدرات و انرژی تمرین", "جو دوسر پرک (Oatmeal)", "۵۰۰ گرم"),
            GroceryItem("banana", "کربوهیدرات و انرژی تمرین", "موز تازه", "۱۰ عدد"),
            GroceryItem("dates", "کربوهیدرات و انرژی تمرین", "خرما تازه", "۱ جعبه"),
            GroceryItem("almonds", "چربی‌های سالم و مغزیجات", "بادام درختی خام", "۲۰۰ گرم"),
            GroceryItem("olive_oil", "چربی‌های سالم و مغزیجات", "روغن زیتون فرابکر", "۱ بطری کوچک"),
            GroceryItem("walnuts", "چربی‌های سالم و مغزیجات", "گردوی تازه", "۱۵۰ گرم"),
            GroceryItem("salad_base", "سبزیجات، میوه و لبنیات", "گوجه، خیار و سبزی خوردن", "۲.۵ کیلوگرم"),
            GroceryItem("broccoli", "سبزیجات، میوه و لبنیات", "کاهو پیچ و کلم بروکلی", "۲ عدد"),
            GroceryItem("lemon", "سبزیجات، میوه و لبنیات", "لیمو ترش تازه", "۱ کیلوگرم"),
            GroceryItem("yogurt", "سبزیجات، میوه و لبنیات", "ماست کم‌چرب پروبیوتیک", "۲ دبه کوچک"),
            GroceryItem("magnesium", "مکمل‌ها و نوشیدنی", "کپسول منیزیم (Magnesium B6)", "۱ بسته"),
            GroceryItem("caffeine", "مکمل‌ها و نوشیدنی", "چای سبز و قهوه اسپرسو", "به مقدار نیاز")
        )
    }

    fun formatMinutesUntil(targetTimeHHmm: String): Pair<Int, Int>? {
        val parts = targetTimeHHmm.split(":")
        if (parts.size != 2) return null
        val tH = parts[0].toIntOrNull() ?: return null
        val tM = parts[1].toIntOrNull() ?: return null
        val targetMin = tH * 60 + tM
        val nowMin = TehranTime.currentMinutesOfDay()
        val diff = targetMin - nowMin
        return if (diff > 0) Pair(diff / 60, diff % 60) else null
    }

    fun offsetMinutes(timeHHmm: String, deltaMinutes: Int): String {
        val parts = timeHHmm.split(":")
        if (parts.size != 2) return timeHHmm
        val h = parts[0].toIntOrNull() ?: return timeHHmm
        val m = parts[1].toIntOrNull() ?: return timeHHmm
        val total = ((h * 60 + m + deltaMinutes) % 1440 + 1440) % 1440
        val nh = total / 60
        val nm = total % 60
        return String.format(Locale.US, "%02d:%02d", nh, nm)
    }

    fun computeOfflineCalibration(
        profile: UserProfile,
        days: List<DayAdherence>,
        stats: AdherenceStats,
        weights: List<WeightEntry>
    ): CalibrationRecommendation {
        val recentWeights = weights.takeLast(7)
        val weightDelta = if (recentWeights.size >= 2) {
            ((recentWeights.last().weight - recentWeights.first().weight) * 100.0).roundToInt() / 100.0
        } else {
            0.0
        }
        val trendText = when {
            recentWeights.size < 2 -> "داده وزن کافی نیست (کمتر از ۲ ثبت در هفته)"
            weightDelta > 0.15 -> "افزایش +${weightDelta}kg"
            weightDelta < -0.15 -> "کاهش ${weightDelta}kg"
            else -> "ثابت (${weightDelta}kg)"
        }

        // Identify most frequently missed meal
        val mealMissCounts = mutableMapOf<String, Int>()
        val mealLabels = mutableMapOf<String, String>()
        days.forEach { d ->
            d.dayMeals.forEach { m ->
                mealLabels[m.id] = m.name
                if (m.id !in d.eaten) {
                    mealMissCounts[m.id] = (mealMissCounts[m.id] ?: 0) + 1
                }
            }
        }
        val worstEntry = mealMissCounts.maxByOrNull { it.value }
        val missedPattern = if (worstEntry != null && worstEntry.value >= 2) {
            "بیشترین وعده جاافتاده: ${mealLabels[worstEntry.key] ?: worstEntry.key} (${worstEntry.value} بار در ۷ روز)"
        } else {
            "الگوی وعده‌ها متوازن است."
        }

        var calDelta = 0
        var proDelta = 0
        var carbDelta = 0
        var fatDelta = 0
        val summary: String

        when (profile.strategy) {
            "recomp_cut", "fast_loss" -> {
                if (stats.mealAdherence >= 75 && recentWeights.size >= 2 && weightDelta >= -0.1) {
                    calDelta = -120
                    carbDelta = -25
                    fatDelta = -3
                    summary = "به دلیل پایبندی خوب و توقف کاهش وزن، کاهش ملایم ۱۲۰ کالری از کربوهیدرات اعمال می‌شود."
                } else if (recentWeights.size >= 2 && weightDelta < -1.1) {
                    calDelta = 120
                    proDelta = 10
                    carbDelta = 20
                    summary = "سرعت کاهش وزن بالاست؛ برای حفظ توده عضلانی (هرم هلمز)، ۱۲۰ کالری و ۱۰ گرم پروتئین اضافه می‌شود."
                } else if (stats.mealAdherence < 60) {
                    summary = "پایبندی زیر ۶۰٪ است؛ قبل از تغییر کالری، ساده‌سازی وعده‌ها اولویت دارد."
                } else {
                    summary = "روند فعلی کاملاً منطبق بر استاندارد علمی است؛ اهداف فعلی حفظ می‌شوند."
                }
            }
            "lean_bulk" -> {
                if (stats.mealAdherence >= 75 && recentWeights.size >= 2 && weightDelta <= 0.1) {
                    calDelta = 150
                    carbDelta = 30
                    fatDelta = 4
                    summary = "برای تداوم عضله‌سازی تمیز، ۱۵۰ کالری مازاد کنترل‌شده اضافه می‌شود."
                } else if (recentWeights.size >= 2 && weightDelta > 0.6) {
                    calDelta = -100
                    carbDelta = -20
                    summary = "افزایش وزن سریع‌تر از هدف است؛ کاهش ۱۰۰ کالری جهت جلوگیری از جذب چربی اضافی."
                } else {
                    summary = "روند حجم تمیز در محدوده استاندارد است."
                }
            }
            else -> {
                summary = "اهداف متابولیک در حالت نگهداری متوازن هستند."
            }
        }

        val simplification = if (worstEntry != null && worstEntry.value >= 3) {
            "پیشنهاد ساده‌سازی: وعده «${mealLabels[worstEntry.key] ?: worstEntry.key}» را به یک گزینه ۲ دقیقه‌ای (مثل ماست ایسلندی + موز یا شیک پروتئین) تبدیل کنید یا با وعده اصلی ادغام نمایید."
        } else if (stats.mealAdherence < 70) {
            "پیشنهاد ساده‌سازی: اجرای ۴ وعده متمرکزتر به جای ۵ وعده با آماده‌سازی قبلی (Meal Prep) پایبندی شما را به بالای ۸۵٪ می‌رساند."
        } else {
            "ساختار ۵ وعده فعلی با برنامه روزانه شما کاملاً سازگار است."
        }

        val hydrationAdvice = if (stats.waterAdherence < 70) {
            "پایبندی آب‌رسانی ${stats.waterAdherence}% است؛ یک بطری ۷۵۰ میلی‌لیتری را کنار میز/کیف تمرین بگذارید و هر ۲ ساعت بنوشید."
        } else {
            "آب‌رسانی هفتگی در وضعیت بسیار خوب (${stats.waterAdherence}%) قرار دارد."
        }

        return CalibrationRecommendation(
            source = "offline",
            summary = summary,
            weightTrendText = trendText,
            calorieDelta = calDelta,
            proteinDelta = proDelta,
            carbsDelta = carbDelta,
            fatsDelta = fatDelta,
            mealSimplification = simplification,
            hydrationAdvice = hydrationAdvice,
            missedMealPattern = missedPattern
        )
    }
}

