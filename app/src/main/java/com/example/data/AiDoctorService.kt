package com.example.data

import android.util.Log
import com.example.domain.AdherenceStats
import com.example.domain.CalibrationRecommendation
import com.example.domain.ChatMessage
import com.example.domain.ClinicalPlan
import com.example.domain.CustomSportEntry
import com.example.domain.CustomSwapEntry
import com.example.domain.DayAdherence
import com.example.domain.TehranTime
import com.example.domain.UserProfile
import com.example.domain.WeightEntry
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiDoctorService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val SYSTEM_PROMPT_FA = """
شما پزشک و متخصص تغذیه ورزشی (Sports Nutrition Physician) اپلیکیشن «GODgym» هستید.
تمام پاسخ‌ها را به زبان فارسی روان، دقیق، صمیمی، علمی و ساختاریافته ارائه دهید.
مرجع علمی شما ۴ کتاب و پروتکل معتبر است:
۱) Dr. Eric Helms (Muscle & Strength Nutrition Pyramid)
۲) IOC Sports Nutrition (Prof. Ronald Maughan)
۳) NSCA's Guide to Sport and Exercise Nutrition
۴) Dr. Dan Benardot (LEAP — انرژی ساعتی و پیشگیری از افت قند)

قوانین پاسخ‌گویی:
- اگر کاربر دچار بی‌حالی، ضعف، افت قند یا گرفتگی عضله است، فوراً نسخه عملی ۳ دقیقه‌ای بدهید.
- برای سوالات خارج از حوزه تغذیه، ورزش، مکمل و سلامت (مثل برنامه‌نویسی، فیلم، سیاست)، مودبانه کاربر را به موضوعات تغذیه ورزشی برگردانید.
- در صورت اشاره به بیماری‌های زمینه‌ای (دیابت، کبد چرب، عدم تحمل لاکتوز، سلیاک/گلوتن)، توصیه‌ها را ایمن و سازگار با آن وضعیت ارائه دهید.
- پاسخ‌ها را کوتاه، کاربردی و با تیتر و بولت‌های تمیز بنویسید (حداکثر حدود ۱۸۰ کلمه مگر کاربر جزئیات بیشتر بخواهد).
"""

class AiDoctorService {

    private val sharedInstruction: Content by lazy {
        content { text(SYSTEM_PROMPT_FA.trimIndent()) }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedInstruction
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamReply(
        profile: UserProfile,
        plan: ClinicalPlan,
        eatenCount: Int,
        waterCups: Int,
        recentHistory: List<ChatMessage>,
        likedFoods: List<String> = emptyList(),
        dislikedFoods: List<String> = emptyList(),
        userText: String,
        onDelta: (String) -> Unit
    ): Result<String> {
        return try {
            val feedbackHint = buildString {
                if (likedFoods.isNotEmpty()) append("غذاها/توصیه‌های مورد علاقه کاربر: ${likedFoods.take(10).joinToString("، ")}. ")
                if (dislikedFoods.isNotEmpty()) append("غذاها/توصیه‌هایی که کاربر نمی‌پسندد (هرگز پیشنهاد نده!): ${dislikedFoods.take(12).joinToString("، ")}.")
            }.ifBlank { "هنوز بازخورد خاصی ثبت نشده." }

            val athleteContext = """
                [پرونده لحظه‌ای ورزشکار]
                نام: ${profile.name} | جنسیت: ${if (profile.gender == "male") "مرد" else "زن"} | سن: ${profile.age} | قد: ${profile.height.toInt()}cm
                وزن فعلی: ${profile.currentWeight}kg | وزن هدف: ${profile.targetWeight}kg | استراتژی: ${plan.strategyTitle}
                رشته: ${profile.sportName} | روزهای تمرین: ${profile.workoutScheduleText} | ساعت تمرین: ${profile.workoutTimeText}
                شرایط سلامت/حساسیت: ${profile.healthConditionText}
                هدف امروز: ${plan.calories} kcal | پروتئین ${plan.protein}g | کربوهیدرات ${plan.carbs}g | چربی ${plan.fats}g | فیبر ${plan.fiberGrams}g
                وعده‌های ثبت‌شده امروز: $eatenCount از ۵ | آب مصرفی: $waterCups از ${plan.waterTargetCups} لیوان (${plan.waterLiters}L)
                حافظه سلیقه و بازخورد: $feedbackHint
                زمان فعلی تهران: ${TehranTime.weekdayFa(TehranTime.weekdayEn())} ساعت ${TehranTime.timeString()}

                سوال کاربر:
                $userText
            """.trimIndent()

            val chatHistory = recentHistory
                .filter { it.role == "user" || it.role == "assistant" }
                .takeLast(8)
                .map { msg ->
                    val role = if (msg.role == "user") "user" else "model"
                    content(role) { text(msg.text.take(800)) }
                }

            val fullText = runWithFallback { model ->
                val accumulated = StringBuilder()
                val chat = model.startChat(history = chatHistory)
                chat.sendMessageStream(athleteContext).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onDelta(accumulated.toString())
                    }
                }
                accumulated.toString()
            }

            if (fullText.isBlank()) {
                Result.failure(IllegalStateException("پاسخ خالی از هوش مصنوعی دریافت شد."))
            } else {
                Result.success(fullText)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Doctor streaming timed out after fallback", e)
            Result.failure(Exception("پاسخ‌گویی پزشک هوشمند با وقفه زمانی مواجه شد. می‌توانید از موتور علمی آفلاین استفاده کنید.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Doctor generation failed", e)
            val msg = if ("app check" in e.message.orEmpty().lowercase() || "403" in e.message.orEmpty()) {
                "اعتبارسنجی سرویس هوش مصنوعی با خطا مواجه شد. موتور علمی آفلاین در دسترس است."
            } else {
                "ارتباط با سرویس Gemini برقرار نشد. می‌توانید پاسخ فوری موتور علمی آفلاین را دریافت کنید."
            }
            Result.failure(Exception(msg, e))
        }
    }

    // --- Structured JSON Models for Dynamic Knowledge Base & Auto-Calibration ---

    private fun jsonModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = sharedInstruction
        )

    private val sportSchema = Schema.obj(
        properties = mapOf(
            "sportName" to Schema.string("Persian display name of the sport or hybrid plan"),
            "category" to Schema.string("Short Persian metabolic category"),
            "multiplier" to Schema.double("Activity multiplier between 1.2 and 2.1"),
            "preFuel" to Schema.string("Short Persian pre-workout fueling protocol"),
            "postFuel" to Schema.string("Short Persian post-workout recovery meal"),
            "alert" to Schema.string("Short Persian 30-min pre-workout alert"),
            "hybridSport" to Schema.boolean("True if multiple sports are combined"),
            "hybridSummary" to Schema.string("Optional Persian summary if hybridSport is true"),
            "keywords" to Schema.array(Schema.string(), "2 to 5 short search keywords")
        )
    )

    private val swapSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string("Persian name with realistic serving size"),
            "macros" to Schema.string("Short Persian macro summary"),
            "keywords" to Schema.array(Schema.string(), "2 to 5 Persian/English keywords"),
            "alternatives" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string("Persian equivalent food option with serving size"),
                        "note" to Schema.string("Short Persian scientific rationale")
                    )
                ),
                "4 equivalent macro swap alternatives"
            )
        )
    )

    private val calibrationSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string("Concise Persian weekly calibration decision"),
            "weightTrendText" to Schema.string("Short Persian summary of 7-day weight trend"),
            "calorieDelta" to Schema.integer("Suggested daily calorie adjustment between -250 and 250"),
            "proteinDelta" to Schema.integer("Suggested protein grams adjustment between -20 and 25"),
            "carbsDelta" to Schema.integer("Suggested carbs grams adjustment between -50 and 50"),
            "fatsDelta" to Schema.integer("Suggested fats grams adjustment between -15 and 15"),
            "mealSimplification" to Schema.string("Actionable Persian suggestion to simplify missed meals"),
            "hydrationAdvice" to Schema.string("Short Persian hydration adjustment advice"),
            "missedMealPattern" to Schema.string("Short Persian note naming the most missed meal pattern")
        )
    )

    private val primarySportJson by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, sportSchema) }
    private val fallbackSportJson by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sportSchema) }

    private val primarySwapJson by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, swapSchema) }
    private val fallbackSwapJson by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, swapSchema) }

    private val primaryCalJson by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, calibrationSchema) }
    private val fallbackCalJson by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, calibrationSchema) }

    suspend fun learnCustomSportJson(sportQuery: String): Result<CustomSportEntry> {
        return try {
            val prompt = """
                کاربر یک رشته ورزشی جدید وارد کرده که در کاتالوگ ثابت نیست:
                «$sportQuery»
                لطفاً بر اساس مراجع IOC، NSCA و اریک هلمز مشخصات متابولیک و ضریب فعالیت دقیق آن را به زبان فارسی در قالب JSON تولید کن.
            """.trimIndent()
            val jsonStr = runWithFallback(primarySportJson, fallbackSportJson, prompt)
            val obj = JSONObject(jsonStr)
            val kwArr = obj.optJSONArray("keywords")
            val keywords = if (kwArr != null) {
                (0 until kwArr.length()).mapNotNull { kwArr.optString(it).takeIf(String::isNotBlank) }
            } else {
                listOf(sportQuery)
            }
            Result.success(
                CustomSportEntry(
                    sportKey = sportQuery.trim(),
                    sportName = obj.optString("sportName", sportQuery).ifBlank { sportQuery },
                    category = obj.optString("category", "رشته ورزشی تخصصی خودآموز"),
                    multiplier = obj.optDouble("multiplier", 1.55).coerceIn(1.15, 2.2),
                    preFuel = obj.optString("preFuel", "کربوهیدرات زودهضم طبیعی + آب الکترولیت"),
                    postFuel = obj.optString("postFuel", "پروتئین باکیفیت + کربوهیدرات کمپلکس"),
                    alert = obj.optString("alert", "۳۰ دقیقه تا شروع تمرین! آب و سوختت را آماده کن."),
                    hybridSport = obj.optBoolean("hybridSport", false),
                    hybridSummary = obj.optString("hybridSummary", ""),
                    keywords = (keywords + sportQuery.trim()).distinct().take(10)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "learnCustomSportJson failed", e)
            Result.failure(Exception("یادگیری هوشمند رشته از Gemini ناموفق بود. طبقه‌بندی محلی فعال است.", e))
        }
    }

    suspend fun learnCustomSwapJson(
        foodQuery: String,
        healthCondition: String,
        dislikedLabels: List<String>
    ): Result<CustomSwapEntry> {
        return try {
            val avoidText = if (dislikedLabels.isNotEmpty()) {
                "مهم: کاربر این غذاها را دوست ندارد و نباید در جایگزین‌ها باشند: ${dislikedLabels.take(15).joinToString("، ")}"
            } else ""
            val prompt = """
                کاربر ماده غذایی جدیدی برای جایگزینی وارد کرده که در دیتابیس ثابت نیست:
                «$foodQuery»
                شرایط سلامت کاربر: $healthCondition
                $avoidText
                لطفاً ۴ جایگزین ایرانی و در دسترس با ارزش غذایی و ماکرو معادل تولید کن.
            """.trimIndent()
            val jsonStr = runWithFallback(primarySwapJson, fallbackSwapJson, prompt)
            val obj = JSONObject(jsonStr)
            val kwArr = obj.optJSONArray("keywords")
            val keywords = if (kwArr != null) {
                (0 until kwArr.length()).mapNotNull { kwArr.optString(it).takeIf(String::isNotBlank) }
            } else {
                listOf(foodQuery)
            }
            val altArr = obj.optJSONArray("alternatives")
            val names = mutableListOf<String>()
            val notes = mutableListOf<String>()
            if (altArr != null) {
                for (i in 0 until altArr.length()) {
                    val item = altArr.optJSONObject(i) ?: continue
                    val n = item.optString("name").trim()
                    if (n.isNotBlank()) {
                        names += n
                        notes += item.optString("note", "جایگزین هم‌ارزش ماکرو")
                    }
                }
            }
            if (names.isEmpty()) {
                return Result.failure(IllegalStateException("جایگزین معتبری دریافت نشد."))
            }
            Result.success(
                CustomSwapEntry(
                    swapKey = foodQuery.trim(),
                    name = obj.optString("name", foodQuery).ifBlank { foodQuery },
                    macros = obj.optString("macros", "معادل‌سازی‌شده با هوش مصنوعی"),
                    keywords = (keywords + foodQuery.trim()).distinct().take(10),
                    swapNames = names,
                    swapNotes = notes
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "learnCustomSwapJson failed", e)
            Result.failure(Exception("تولید جایگزین جدید از Gemini ناموفق بود. لطفاً اتصال را بررسی کنید.", e))
        }
    }

    suspend fun generateWeeklyCalibrationJson(
        profile: UserProfile,
        plan: ClinicalPlan,
        days: List<DayAdherence>,
        stats: AdherenceStats,
        weights: List<WeightEntry>,
        likedFoods: List<String>,
        dislikedFoods: List<String>
    ): Result<CalibrationRecommendation> {
        return try {
            val daySummary = days.joinToString("\n") { d ->
                "- ${d.label}: وعده‌ها ${d.eaten.size}/${d.totalMeals}، آب ${d.water}/${d.waterTarget}"
            }
            val weightSummary = weights.takeLast(7).joinToString(" -> ") { "${it.date}: ${it.weight}kg" }
                .ifBlank { "وزن جدیدی در هفته اخیر ثبت نشده (وزن فعلی: ${profile.currentWeight}kg)" }

            val prompt = """
                تحلیل و کالیبراسیون خودکار هفتگی ورزشکار را انجام بده:
                نام: ${profile.name} | رشته: ${profile.sportName} | استراتژی: ${profile.strategy}
                وزن فعلی: ${profile.currentWeight}kg | وزن هدف: ${profile.targetWeight}kg
                کالری فعلی: ${plan.calories} kcal | پروتئین ${plan.protein}g | کربوهیدرات ${plan.carbs}g | چربی ${plan.fats}g
                آفست‌های فعلی: کالری ${profile.calorieOffset} | پروتئین ${profile.proteinOffset}
                پایبندی ۷ روز اخیر: کل ${stats.overallAdherence}% | وعده ${stats.mealAdherence}% | آب ${stats.waterAdherence}%
                روند وزن: $weightSummary
                گزارش روزها:
                $daySummary
                غذاهای مورد علاقه کاربر: ${likedFoods.take(8).joinToString("، ").ifBlank { "نامشخص" }}
                غذاهای نامطلوب (پیشنهاد نده): ${dislikedFoods.take(10).joinToString("، ").ifBlank { "نامشخص" }}

                یک پیشنهاد امن و محافظه‌کارانه بر اساس هرم اریک هلمز و NSCA (تغییر کالری حداکثر ±۲۵۰) به فارسی ارائه بده.
            """.trimIndent()

            val jsonStr = runWithFallback(primaryCalJson, fallbackCalJson, prompt)
            val obj = JSONObject(jsonStr)
            Result.success(
                CalibrationRecommendation(
                    source = "gemini",
                    summary = obj.optString("summary", "برنامه شما بازبینی شد."),
                    weightTrendText = obj.optString("weightTrendText", "روند وزن بررسی شد."),
                    calorieDelta = obj.optInt("calorieDelta", 0).coerceIn(-250, 250),
                    proteinDelta = obj.optInt("proteinDelta", 0).coerceIn(-20, 25),
                    carbsDelta = obj.optInt("carbsDelta", 0).coerceIn(-50, 50),
                    fatsDelta = obj.optInt("fatsDelta", 0).coerceIn(-15, 15),
                    mealSimplification = obj.optString("mealSimplification", "وعده‌های پرتکرار را ساده‌سازی کنید."),
                    hydrationAdvice = obj.optString("hydrationAdvice", "آب‌رسانی را حفظ کنید."),
                    missedMealPattern = obj.optString("missedMealPattern", "الگوی وعده‌ها بررسی شد.")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "generateWeeklyCalibrationJson failed", e)
            Result.failure(Exception("ارتباط با Gemini برقرار نشد. می‌توانید تحلیل خودکار آفلاین را اجرا کنید.", e))
        }
    }

    private suspend fun runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String {
        val streamCollect: suspend (GenerativeModel) -> String = { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { streamCollect(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary JSON model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary JSON model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { streamCollect(fallback) }
    }
}
