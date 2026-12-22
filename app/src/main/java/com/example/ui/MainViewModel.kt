package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiDoctorService
import com.example.data.NutritionRepository
import com.example.data.OperationType
import com.example.data.handleFirestoreError
import com.example.domain.AdherenceStats
import com.example.domain.CalibrationRecommendation
import com.example.domain.ChatMessage
import com.example.domain.ClinicalPlan
import com.example.domain.CoachLink
import com.example.domain.CustomSportEntry
import com.example.domain.CustomSwapEntry
import com.example.domain.DailyLog
import com.example.domain.DailyMeal
import com.example.domain.DayAdherence
import com.example.domain.GroceryItem
import com.example.domain.HealthScoreBreakdown
import com.example.domain.IngredientSwapper
import com.example.domain.NutritionEngine
import com.example.domain.OfflineDoctorEngine
import com.example.domain.RemoteAppConfig
import com.example.domain.SportAnalysis
import com.example.domain.SportsCatalog
import com.example.domain.SwapEntry
import com.example.domain.TehranTime
import com.example.domain.UserFeedback
import com.example.domain.UserProfile
import com.example.domain.WeeklyMeals
import com.example.domain.WeightEntry
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

data class MainUiState(
    val isLoading: Boolean = true,
    val fatalError: String? = null,
    val userId: String = "",
    val profileExists: Boolean = false,
    val profile: UserProfile = UserProfile(),
    val showOnboardingEditor: Boolean = false,
    val darkTheme: Boolean = true,
    val todayDate: String = TehranTime.dateString(0),
    val todayWeekdayEn: String = TehranTime.weekdayEn(0),
    val todayWeekdayFa: String = TehranTime.weekdayFa(TehranTime.weekdayEn(0)),
    val daysByDate: Map<String, DailyLog> = emptyMap(),
    val todayLog: DailyLog = DailyLog(),
    val weights: List<WeightEntry> = emptyList(),
    val groceryStates: Map<String, Boolean> = emptyMap(),
    val messages: List<ChatMessage> = emptyList(),
    val coachLinks: List<CoachLink> = emptyList(),
    val clinicalPlan: ClinicalPlan = NutritionEngine.calculateClinicalPlan(UserProfile()),
    val todayMeals: List<DailyMeal> = emptyList(),
    val healthScore: HealthScoreBreakdown = HealthScoreBreakdown(),
    val past7Days: List<DayAdherence> = emptyList(),
    val adherenceStats: AdherenceStats = AdherenceStats(0, 0, 0, 0, 0, 0, 0, "", ""),
    val groceryItems: List<GroceryItem> = emptyList(),
    val dailyTip: Pair<String, String> = SportsCatalog.dailyScienceTips.first(),
    val isStreamingAi: Boolean = false,
    val streamingAiText: String = "",
    val aiError: String? = null,
    val lastFailedPrompt: String? = null,
    val snackbarMessage: String? = null,
    val isSaving: Boolean = false,
    val customSports: List<CustomSportEntry> = emptyList(),
    val customSwaps: List<CustomSwapEntry> = emptyList(),
    val allSwapEntries: List<SwapEntry> = IngredientSwapper.database,
    val feedbackMap: Map<String, UserFeedback> = emptyMap(),
    val feedbackByKey: Map<String, String> = emptyMap(),
    val likedLabels: List<String> = emptyList(),
    val dislikedLabels: List<String> = emptyList(),
    val isLearningSport: Boolean = false,
    val isLearningSwap: Boolean = false,
    val isCalibrating: Boolean = false,
    val calibrationRecommendation: CalibrationRecommendation? = null,
    val isDeletingAccount: Boolean = false,
    val remoteConfig: RemoteAppConfig? = null
)

class MainViewModel(
    private val repository: NutritionRepository,
    private val aiDoctorService: AiDoctorService,
    private val uid: String,
    private val displayNameFallback: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MainUiState(
            userId = uid,
            profile = UserProfile(
                userId = uid,
                name = displayNameFallback.ifBlank { "ورزشکار" }
            )
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _localTheme = MutableStateFlow<Boolean?>(null)
    private val _profileLoaded = MutableStateFlow(false)
    private val _profileState = MutableStateFlow<UserProfile?>(null)
    private val _daysState = MutableStateFlow<Map<String, DailyLog>>(emptyMap())
    private val _weightsState = MutableStateFlow<List<WeightEntry>>(emptyList())
    private val _groceryState = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    private val _messagesState = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val _coachLinksState = MutableStateFlow<List<CoachLink>>(emptyList())
    private val _customSportsState = MutableStateFlow<List<CustomSportEntry>>(emptyList())
    private val _customSwapsState = MutableStateFlow<List<CustomSwapEntry>>(emptyList())
    private val _feedbackState = MutableStateFlow<Map<String, UserFeedback>>(emptyMap())
    private val _remoteConfigState = MutableStateFlow<RemoteAppConfig?>(null)

    init {
        startObservers()
        combineDerivedState()
    }

    private fun startObservers() {
        viewModelScope.launch {
            repository.observeProfile(uid)
                .catch { error ->
                    if (error is CancellationException) throw error
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    val msg = handleFirestoreError(fsError ?: error, OperationType.GET, "users/$uid")
                    _uiState.update { it.copy(isLoading = false, fatalError = msg) }
                }
                .collect { profile ->
                    _profileState.value = profile
                    _profileLoaded.value = true
                }
        }

        viewModelScope.launch {
            repository.observeDays(uid)
                .catch { error ->
                    if (error is CancellationException) throw error
                    val msg = handleFirestoreError(error, OperationType.LIST, "users/$uid/days")
                    _uiState.update { it.copy(snackbarMessage = msg) }
                }
                .collect { _daysState.value = it }
        }

        viewModelScope.launch {
            repository.observeWeights(uid)
                .catch { error ->
                    if (error is CancellationException) throw error
                    val msg = handleFirestoreError(error, OperationType.LIST, "users/$uid/weights")
                    _uiState.update { it.copy(snackbarMessage = msg) }
                }
                .collect { _weightsState.value = it }
        }

        viewModelScope.launch {
            repository.observeGrocery(uid)
                .catch { error ->
                    if (error is CancellationException) throw error
                    val msg = handleFirestoreError(error, OperationType.LIST, "users/$uid/grocery")
                    _uiState.update { it.copy(snackbarMessage = msg) }
                }
                .collect { _groceryState.value = it }
        }

        viewModelScope.launch {
            repository.observeMessages(uid)
                .catch { error ->
                    if (error is CancellationException) throw error
                    val msg = handleFirestoreError(error, OperationType.LIST, "users/$uid/messages")
                    _uiState.update { it.copy(snackbarMessage = msg) }
                }
                .collect { _messagesState.value = it }
        }

        viewModelScope.launch {
            repository.observeCoachLinks(uid)
                .catch { error ->
                    if (error is CancellationException) throw error
                    val msg = handleFirestoreError(error, OperationType.LIST, "coachLinks")
                    _uiState.update { it.copy(snackbarMessage = msg) }
                }
                .collect { _coachLinksState.value = it }
        }

        viewModelScope.launch {
            repository.observeCustomSports(uid)
                .catch { error ->
                    if (error is CancellationException) throw error
                    val msg = handleFirestoreError(error, OperationType.LIST, "users/$uid/customSports")
                    _uiState.update { it.copy(snackbarMessage = msg) }
                }
                .collect { _customSportsState.value = it }
        }

        viewModelScope.launch {
            repository.observeCustomSwaps(uid)
                .catch { error ->
                    if (error is CancellationException) throw error
                    val msg = handleFirestoreError(error, OperationType.LIST, "users/$uid/customSwaps")
                    _uiState.update { it.copy(snackbarMessage = msg) }
                }
                .collect { _customSwapsState.value = it }
        }

        viewModelScope.launch {
            repository.observeFeedback(uid)
                .catch { error ->
                    if (error is CancellationException) throw error
                    val msg = handleFirestoreError(error, OperationType.LIST, "users/$uid/feedback")
                    _uiState.update { it.copy(snackbarMessage = msg) }
                }
                .collect { _feedbackState.value = it }
        }

        viewModelScope.launch {
            repository.observeRemoteConfig()
                .catch { error ->
                    if (error is CancellationException) throw error
                    _remoteConfigState.value = null
                }
                .collect { _remoteConfigState.value = it }
        }
    }

    private fun combineDerivedState() {
        viewModelScope.launch {
            combine(
                _profileLoaded,
                _profileState,
                _daysState,
                _weightsState,
                _groceryState
            ) { loaded, prof, days, weights, grocery ->
                Tuple5(loaded, prof, days, weights, grocery)
            }.combine(
                combine(_messagesState, _coachLinksState, _localTheme) { msgs, links, theme ->
                    Triple(msgs, links, theme)
                }
            ) { core, extra ->
                Pair(core, extra)
            }.combine(
                combine(_customSportsState, _customSwapsState, _feedbackState, _remoteConfigState) { sports, swaps, fb, cfg ->
                    Quad(sports, swaps, fb, cfg)
                }
            ) { pair, learning ->
                val (core, extra) = pair
                val (loaded, prof, days, weights, grocery) = core
                val (msgs, links, localTheme) = extra
                val (customSports, customSwaps, feedbackMap, remoteConfig) = learning

                val resolvedProfile = prof ?: UserProfile(
                    userId = uid,
                    name = displayNameFallback.ifBlank { "ورزشکار" },
                    darkTheme = localTheme ?: true
                )
                val darkTheme = localTheme ?: resolvedProfile.darkTheme
                val todayDate = TehranTime.dateString(0)
                val todayWeekdayEn = TehranTime.weekdayEn(0)
                val todayWeekdayFa = TehranTime.weekdayFa(todayWeekdayEn)
                val plan = NutritionEngine.calculateClinicalPlan(resolvedProfile)
                val todayMeals = WeeklyMeals.getDailyMealsForUser(resolvedProfile, todayWeekdayEn)
                val todayLog = days[todayDate] ?: DailyLog(userId = uid, date = todayDate)
                val healthScore = NutritionEngine.calculateHealthScore(
                    profile = resolvedProfile,
                    plan = plan,
                    eatenCount = todayLog.eaten.size,
                    waterCups = todayLog.water
                )
                val past7 = NutritionEngine.getPast7DaysList(resolvedProfile, plan, days)
                val adherence = NutritionEngine.calculate7DayAdherence(past7)
                val groceryItems = NutritionEngine.generateGroceryItems(resolvedProfile.currentWeight)
                val dayOfYear = Calendar.getInstance(TimeZone.getTimeZone("Asia/Tehran"))
                    .get(Calendar.DAY_OF_YEAR)
                val localTip = SportsCatalog.dailyScienceTips[dayOfYear % SportsCatalog.dailyScienceTips.size]
                val tip = if (remoteConfig != null &&
                    remoteConfig.scienceTipTitle.isNotBlank() &&
                    remoteConfig.scienceTipBody.isNotBlank()
                ) {
                    remoteConfig.scienceTipTitle to remoteConfig.scienceTipBody
                } else {
                    localTip
                }

                val likedLabels = feedbackMap.values.filter { it.sentiment == "like" }.map { it.label }.distinct()
                val dislikedLabels = feedbackMap.values.filter { it.sentiment == "dislike" }.map { it.label }.distinct()
                val feedbackByKey = feedbackMap.values.associate { it.targetKey to it.sentiment }
                val allSwaps = customSwaps.map { it.toSwapEntry() } + IngredientSwapper.database

                _uiState.value.copy(
                    isLoading = !loaded && _uiState.value.fatalError == null,
                    profileExists = prof != null,
                    profile = resolvedProfile,
                    darkTheme = darkTheme,
                    todayDate = todayDate,
                    todayWeekdayEn = todayWeekdayEn,
                    todayWeekdayFa = todayWeekdayFa,
                    daysByDate = days,
                    todayLog = todayLog,
                    weights = weights,
                    groceryStates = grocery,
                    messages = msgs,
                    coachLinks = links,
                    clinicalPlan = plan,
                    todayMeals = todayMeals,
                    healthScore = healthScore,
                    past7Days = past7,
                    adherenceStats = adherence,
                    groceryItems = groceryItems,
                    dailyTip = tip,
                    customSports = customSports,
                    customSwaps = customSwaps,
                    allSwapEntries = allSwaps,
                    feedbackMap = feedbackMap,
                    feedbackByKey = feedbackByKey,
                    likedLabels = likedLabels,
                    dislikedLabels = dislikedLabels,
                    remoteConfig = remoteConfig
                )
            }.collect { next ->
                _uiState.value = next
            }
        }
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun clearFatalError() {
        _uiState.update { it.copy(fatalError = null) }
    }

    fun openOnboardingEditor() {
        _uiState.update { it.copy(showOnboardingEditor = true) }
    }

    fun closeOnboardingEditor() {
        _uiState.update { it.copy(showOnboardingEditor = false) }
    }

    fun completeOnboarding(updated: UserProfile) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val finalProfile = updated.copy(
                userId = uid,
                onboardingCompleted = true,
                darkTheme = _uiState.value.darkTheme
            )
            val result = repository.saveProfile(finalProfile)
            _uiState.update { state ->
                if (result.isSuccess) {
                    state.copy(
                        isSaving = false,
                        showOnboardingEditor = false,
                        snackbarMessage = "برنامه بالینی شما با موفقیت صادر و در ابر ذخیره شد!"
                    )
                } else {
                    state.copy(
                        isSaving = false,
                        snackbarMessage = result.exceptionOrNull()?.message ?: "خطا در ذخیره پروفایل"
                    )
                }
            }
            if (result.isSuccess) {
                // Record initial weight if none exists yet
                if (_uiState.value.weights.isEmpty()) {
                    repository.addWeight(TehranTime.dateString(0), finalProfile.currentWeight, "وزن شروع برنامه")
                }
                syncCoachTelemetryIfNeeded(finalProfile)
            }
        }
    }

    fun toggleDarkTheme() {
        val nextDark = !_uiState.value.darkTheme
        _localTheme.value = nextDark
        _uiState.update { it.copy(darkTheme = nextDark) }
        if (_uiState.value.profileExists) {
            viewModelScope.launch {
                repository.patchProfileFields(mapOf("darkTheme" to nextDark))
            }
        }
    }

    fun toggleCoachMode() {
        val nextMode = !_uiState.value.profile.coachMode
        viewModelScope.launch {
            if (_uiState.value.profileExists) {
                repository.patchProfileFields(mapOf("coachMode" to nextMode))
            }
            if (nextMode) {
                ensureSelfCoachLink()
            }
        }
    }

    fun toggleMeal(date: String, mealId: String) {
        viewModelScope.launch {
            val result = repository.toggleMeal(date, mealId)
            if (result.isFailure) {
                _uiState.update {
                    it.copy(snackbarMessage = result.exceptionOrNull()?.message ?: "خطا در ثبت وعده")
                }
            } else if (date == TehranTime.dateString(0)) {
                val (eaten, water) = result.getOrThrow()
                syncCoachTelemetryQuietly(eaten.size, water)
            }
        }
    }

    fun adjustWater(date: String, delta: Int) {
        val current = _uiState.value.daysByDate[date]?.water ?: 0
        val next = (current + delta).coerceIn(0, 40)
        if (next == current) return
        viewModelScope.launch {
            val result = repository.setWater(date, next)
            if (result.isFailure) {
                _uiState.update {
                    it.copy(snackbarMessage = result.exceptionOrNull()?.message ?: "خطا در ثبت آب")
                }
            } else if (date == TehranTime.dateString(0)) {
                val (eaten, water) = result.getOrThrow()
                syncCoachTelemetryQuietly(eaten.size, water)
            }
        }
    }

    fun resetTodayWater() {
        val today = TehranTime.dateString(0)
        viewModelScope.launch {
            val result = repository.setWater(today, 0)
            if (result.isSuccess) {
                _uiState.update { it.copy(snackbarMessage = "لیوان‌های آب امروز صفر شد.") }
                val (eaten, water) = result.getOrThrow()
                syncCoachTelemetryQuietly(eaten.size, water)
            }
        }
    }

    fun logWeight(weightKg: Double, note: String = "") {
        if (weightKg !in 30.0..250.0) {
            _uiState.update { it.copy(snackbarMessage = "وزن واردشده باید بین ۳۰ تا ۲۵۰ کیلوگرم باشد.") }
            return
        }
        viewModelScope.launch {
            val today = TehranTime.dateString(0)
            val addResult = repository.addWeight(today, weightKg, note)
            if (addResult.isSuccess) {
                repository.patchProfileFields(mapOf("currentWeight" to weightKg))
                _uiState.update { it.copy(snackbarMessage = "وزن $weightKg کیلوگرم ثبت و کالری‌ها بازتنظیم شد.") }
                val updatedProf = _uiState.value.profile.copy(currentWeight = weightKg)
                syncCoachTelemetryIfNeeded(updatedProf)
            } else {
                _uiState.update {
                    it.copy(snackbarMessage = addResult.exceptionOrNull()?.message ?: "خطا در ثبت وزن")
                }
            }
        }
    }

    fun toggleGroceryItem(itemKey: String) {
        val current = _uiState.value.groceryStates[itemKey] ?: false
        viewModelScope.launch {
            val res = repository.setGroceryChecked(itemKey, !current)
            if (res.isFailure) {
                _uiState.update {
                    it.copy(snackbarMessage = res.exceptionOrNull()?.message ?: "خطا در ذخیره لیست خرید")
                }
            }
        }
    }

    fun sendDoctorMessage(rawText: String, forceOffline: Boolean = false) {
        val text = rawText.trim()
        if (text.isBlank() || _uiState.value.isStreamingAi) return

        viewModelScope.launch {
            _uiState.update { it.copy(aiError = null, lastFailedPrompt = null) }
            repository.addMessage(role = "user", text = text, source = "user")

            // 1. Check if message is a workout schedule update command
            val scheduleUpdate = OfflineDoctorEngine.detectScheduleUpdate(text)
            if (scheduleUpdate != null) {
                val prof = _uiState.value.profile
                val updatedDays = (prof.workoutDays + scheduleUpdate.weekdayEn).distinct().take(7)
                repository.patchProfileFields(
                    mapOf(
                        "workoutDays" to updatedDays,
                        "workoutTimeText" to scheduleUpdate.timeStr,
                        "workoutAlertTime" to scheduleUpdate.alertStr
                    )
                )
                repository.addMessage(role = "assistant", text = scheduleUpdate.replyText, source = "offline")
                _uiState.update { it.copy(snackbarMessage = "برنامه تمرینی ${scheduleUpdate.weekdayFa} کالیبره شد.") }
                return@launch
            }

            // 2. Check exact instant food swap query when offline forced or explicit swap phrase
            val swapHit = IngredientSwapper.checkInstantFoodSwap(text)
            if (swapHit != null && forceOffline) {
                repository.addMessage(role = "assistant", text = swapHit, source = "swap")
                return@launch
            }

            val snapshot = _uiState.value
            if (forceOffline) {
                val reply = OfflineDoctorEngine.generateClinicalReply(
                    profile = snapshot.profile,
                    plan = snapshot.clinicalPlan,
                    eatenCount = snapshot.todayLog.eaten.size,
                    waterCups = snapshot.todayLog.water,
                    userText = text
                )
                repository.addMessage(role = "assistant", text = reply, source = "offline")
                return@launch
            }

            // 3. Stream live Gemini response via Firebase AI Logic
            _uiState.update { it.copy(isStreamingAi = true, streamingAiText = "") }
            val aiResult = aiDoctorService.streamReply(
                profile = snapshot.profile,
                plan = snapshot.clinicalPlan,
                eatenCount = snapshot.todayLog.eaten.size,
                waterCups = snapshot.todayLog.water,
                recentHistory = snapshot.messages,
                likedFoods = snapshot.likedLabels,
                dislikedFoods = snapshot.dislikedLabels,
                userText = text,
                onDelta = { partial ->
                    _uiState.update { it.copy(streamingAiText = partial) }
                }
            )

            if (aiResult.isSuccess) {
                val reply = aiResult.getOrThrow()
                _uiState.update { it.copy(isStreamingAi = false, streamingAiText = "") }
                repository.addMessage(role = "assistant", text = reply, source = "gemini")
            } else {
                val errMsg = aiResult.exceptionOrNull()?.message
                    ?: "خطا در ارتباط با Gemini. از موتور علمی آفلاین استفاده کنید."
                _uiState.update {
                    it.copy(
                        isStreamingAi = false,
                        streamingAiText = "",
                        aiError = errMsg,
                        lastFailedPrompt = text
                    )
                }
            }
        }
    }

    fun runOfflineDoctorFallback() {
        val failedPrompt = _uiState.value.lastFailedPrompt ?: return
        val snapshot = _uiState.value
        viewModelScope.launch {
            val swapHit = IngredientSwapper.checkInstantFoodSwap(failedPrompt)
            val reply = swapHit ?: OfflineDoctorEngine.generateClinicalReply(
                profile = snapshot.profile,
                plan = snapshot.clinicalPlan,
                eatenCount = snapshot.todayLog.eaten.size,
                waterCups = snapshot.todayLog.water,
                userText = failedPrompt
            )
            val source = if (swapHit != null) "swap" else "offline"
            repository.addMessage(role = "assistant", text = reply, source = source)
            _uiState.update { it.copy(aiError = null, lastFailedPrompt = null) }
        }
    }

    fun dismissAiError() {
        _uiState.update { it.copy(aiError = null, lastFailedPrompt = null) }
    }

    fun linkToCoach(coachUidInput: String) {
        val cleanUid = coachUidInput.trim()
        if (cleanUid.isBlank()) {
            _uiState.update { it.copy(snackbarMessage = "لطفاً شناسه مربی را وارد کنید.") }
            return
        }
        viewModelScope.launch {
            val snapshot = _uiState.value
            val patch = repository.patchProfileFields(mapOf("coachUid" to cleanUid))
            val link = repository.upsertAthleteCoachLink(
                coachUid = cleanUid,
                profile = snapshot.profile.copy(coachUid = cleanUid),
                plan = snapshot.clinicalPlan,
                healthScore = snapshot.healthScore,
                todayEatenCount = snapshot.todayLog.eaten.size,
                todayWater = snapshot.todayLog.water
            )
            if (patch.isSuccess && link.isSuccess) {
                _uiState.update { it.copy(snackbarMessage = "اتصال زنده به پنل مربی برقرار شد.") }
            } else {
                val msg = link.exceptionOrNull()?.message ?: patch.exceptionOrNull()?.message ?: "خطا در اتصال به مربی"
                _uiState.update { it.copy(snackbarMessage = msg) }
            }
        }
    }

    fun ensureSelfCoachLink() {
        viewModelScope.launch {
            val snapshot = _uiState.value
            val res = repository.upsertAthleteCoachLink(
                coachUid = uid,
                profile = snapshot.profile,
                plan = snapshot.clinicalPlan,
                healthScore = snapshot.healthScore,
                todayEatenCount = snapshot.todayLog.eaten.size,
                todayWater = snapshot.todayLog.water
            )
            if (res.isSuccess) {
                _uiState.update { it.copy(snackbarMessage = "کارت زنده شما در پنل مربیگری همگام‌سازی شد.") }
            }
        }
    }

    fun sendCoachMessage(link: CoachLink, message: String) {
        viewModelScope.launch {
            val res = repository.sendCoachMessage(link.id, message)
            _uiState.update {
                it.copy(
                    snackbarMessage = if (res.isSuccess) {
                        "پیام برای ${link.athleteName} ارسال شد."
                    } else {
                        res.exceptionOrNull()?.message ?: "خطا در ارسال پیام مربی"
                    }
                )
            }
        }
    }

    private suspend fun syncCoachTelemetryIfNeeded(profile: UserProfile) {
        val targetCoachUid = profile.coachUid.ifBlank { if (profile.coachMode) uid else "" }
        if (targetCoachUid.isBlank()) return
        val plan = NutritionEngine.calculateClinicalPlan(profile)
        val eaten = _uiState.value.todayLog.eaten.size
        val water = _uiState.value.todayLog.water
        val hs = NutritionEngine.calculateHealthScore(profile, plan, eaten, water)
        repository.upsertAthleteCoachLink(targetCoachUid, profile, plan, hs, eaten, water)
    }

    private suspend fun syncCoachTelemetryQuietly(eatenCount: Int, waterCount: Int) {
        val prof = _uiState.value.profile
        val targetCoachUid = prof.coachUid.ifBlank { if (prof.coachMode) uid else "" }
        if (targetCoachUid.isBlank()) return
        val plan = _uiState.value.clinicalPlan
        val hs = NutritionEngine.calculateHealthScore(prof, plan, eatenCount, waterCount)
        repository.upsertAthleteCoachLink(targetCoachUid, prof, plan, hs, eatenCount, waterCount)
    }

    // --- Self-Improving Engine Actions ---

    fun feedbackSentiment(targetType: String, rawKey: String): String? {
        val docId = repository.safeDocId("fb_$targetType", rawKey)
        return _uiState.value.feedbackByKey[docId]
    }

    fun toggleFeedback(targetType: String, rawKey: String, label: String, sentiment: String) {
        viewModelScope.launch {
            val current = feedbackSentiment(targetType, rawKey)
            val result = if (current == sentiment) {
                repository.clearFeedback(targetType, rawKey)
            } else {
                repository.setFeedback(targetType, rawKey, label, sentiment)
            }
            if (result.isSuccess) {
                val msg = when {
                    current == sentiment -> "بازخورد حذف شد."
                    sentiment == "like" -> "در حافظه ثبت شد: «$label» مورد علاقه شماست."
                    else -> "در حافظه ثبت شد: دیگر «$label» پیشنهاد نمی‌شود."
                }
                _uiState.update { it.copy(snackbarMessage = msg) }
            }
        }
    }

    fun learnCustomSport(query: String, onResolved: (SportAnalysis) -> Unit) {
        val clean = query.trim()
        if (clean.isBlank()) return
        val norm = SportsCatalog.normalizeFa(clean)

        // Check already-learned dynamic knowledge base first
        val cached = _uiState.value.customSports.firstOrNull { entry ->
            norm in SportsCatalog.normalizeFa(entry.sportName) ||
                entry.keywords.any { norm in SportsCatalog.normalizeFa(it) || SportsCatalog.normalizeFa(it) in norm }
        }
        if (cached != null) {
            onResolved(cached.toSportAnalysis())
            _uiState.update { it.copy(snackbarMessage = "از حافظه خودآموز ابری بازیابی شد: ${cached.sportName}") }
            return
        }

        // Otherwise ask Gemini for structured JSON and persist into Dynamic Knowledge Base
        viewModelScope.launch {
            _uiState.update { it.copy(isLearningSport = true) }
            val aiRes = aiDoctorService.learnCustomSportJson(clean)
            if (aiRes.isSuccess) {
                val entry = aiRes.getOrThrow()
                repository.saveCustomSport(entry)
                _uiState.update {
                    it.copy(
                        isLearningSport = false,
                        snackbarMessage = "رشته «${entry.sportName}» از Gemini یاد گرفته و ذخیره شد!"
                    )
                }
                onResolved(entry.toSportAnalysis())
            } else {
                val fallback = SportsCatalog.analyzeSportAndMetabolism(clean)
                _uiState.update {
                    it.copy(
                        isLearningSport = false,
                        snackbarMessage = aiRes.exceptionOrNull()?.message ?: "تحلیل محلی استفاده شد."
                    )
                }
                onResolved(fallback)
            }
        }
    }

    fun learnCustomSwap(foodQuery: String) {
        val clean = foodQuery.trim()
        if (clean.isBlank() || _uiState.value.isLearningSwap) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLearningSwap = true) }
            val snap = _uiState.value
            val aiRes = aiDoctorService.learnCustomSwapJson(
                foodQuery = clean,
                healthCondition = snap.profile.healthConditionText,
                dislikedLabels = snap.dislikedLabels
            )
            if (aiRes.isSuccess) {
                val entry = aiRes.getOrThrow()
                repository.saveCustomSwap(entry)
                _uiState.update {
                    it.copy(
                        isLearningSwap = false,
                        snackbarMessage = "جایگزین «${entry.name}» در دانش ثابت ذخیره شد!"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLearningSwap = false,
                        snackbarMessage = aiRes.exceptionOrNull()?.message ?: "خطا در یادگیری جایگزین جدید"
                    )
                }
            }
        }
    }

    fun runWeeklyCalibration(forceOffline: Boolean = false) {
        if (_uiState.value.isCalibrating) return
        viewModelScope.launch {
            val snap = _uiState.value
            if (forceOffline) {
                val rec = NutritionEngine.computeOfflineCalibration(
                    profile = snap.profile,
                    days = snap.past7Days,
                    stats = snap.adherenceStats,
                    weights = snap.weights
                )
                _uiState.update { it.copy(calibrationRecommendation = rec) }
                return@launch
            }
            _uiState.update { it.copy(isCalibrating = true) }
            val aiRes = aiDoctorService.generateWeeklyCalibrationJson(
                profile = snap.profile,
                plan = snap.clinicalPlan,
                days = snap.past7Days,
                stats = snap.adherenceStats,
                weights = snap.weights,
                likedFoods = snap.likedLabels,
                dislikedFoods = snap.dislikedLabels
            )
            val rec = aiRes.getOrElse {
                NutritionEngine.computeOfflineCalibration(
                    profile = snap.profile,
                    days = snap.past7Days,
                    stats = snap.adherenceStats,
                    weights = snap.weights
                )
            }
            _uiState.update {
                it.copy(
                    isCalibrating = false,
                    calibrationRecommendation = rec,
                    snackbarMessage = if (aiRes.isFailure) "Gemini در دسترس نبود؛ تحلیل علمی آفلاین آماده شد." else null
                )
            }
        }
    }

    fun applyWeeklyCalibration(rec: CalibrationRecommendation) {
        viewModelScope.launch {
            val prof = _uiState.value.profile
            val newCalOff = (prof.calorieOffset + rec.calorieDelta).coerceIn(-600, 600)
            val newProOff = (prof.proteinOffset + rec.proteinDelta).coerceIn(-60, 60)
            val newCarbOff = (prof.carbsOffset + rec.carbsDelta).coerceIn(-120, 120)
            val newFatOff = (prof.fatsOffset + rec.fatsDelta).coerceIn(-40, 40)
            val today = TehranTime.dateString(0)

            val res = repository.patchProfileFields(
                mapOf(
                    "calorieOffset" to newCalOff,
                    "proteinOffset" to newProOff,
                    "carbsOffset" to newCarbOff,
                    "fatsOffset" to newFatOff,
                    "mealSimplificationNote" to rec.mealSimplification.take(400),
                    "lastCalibrationDate" to today,
                    "lastCalibrationSummary" to rec.summary.take(600)
                )
            )
            _uiState.update {
                it.copy(
                    calibrationRecommendation = null,
                    snackbarMessage = if (res.isSuccess) {
                        "کالیبراسیون هفتگی اعمال شد و اهداف روزانه به‌روز شدند!"
                    } else {
                        res.exceptionOrNull()?.message ?: "خطا در اعمال کالیبراسیون"
                    }
                )
            }
            if (res.isSuccess) {
                syncCoachTelemetryIfNeeded(
                    prof.copy(
                        calorieOffset = newCalOff,
                        proteinOffset = newProOff,
                        carbsOffset = newCarbOff,
                        fatsOffset = newFatOff
                    )
                )
            }
        }
    }

    fun dismissCalibration() {
        _uiState.update { it.copy(calibrationRecommendation = null) }
    }

    fun resetCalibrationOffsets() {
        viewModelScope.launch {
            val res = repository.patchProfileFields(
                mapOf(
                    "calorieOffset" to 0,
                    "proteinOffset" to 0,
                    "carbsOffset" to 0,
                    "fatsOffset" to 0,
                    "mealSimplificationNote" to "",
                    "lastCalibrationDate" to "",
                    "lastCalibrationSummary" to ""
                )
            )
            if (res.isSuccess) {
                _uiState.update { it.copy(snackbarMessage = "تنظیمات کالری به فرمول پایه علمی بازگردانده شد.") }
            }
        }
    }

    fun deleteAccountAndData(deleteAuthAccount: suspend () -> Result<Unit>) {
        if (_uiState.value.isDeletingAccount) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingAccount = true) }
            val dataResult = repository.deleteAllUserData()
            if (dataResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isDeletingAccount = false,
                        snackbarMessage = dataResult.exceptionOrNull()?.message
                            ?: "خطا در حذف داده‌های ابری. لطفاً دوباره تلاش کنید."
                    )
                }
                return@launch
            }
            val authResult = deleteAuthAccount()
            if (authResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isDeletingAccount = false,
                        snackbarMessage = authResult.exceptionOrNull()?.message
                            ?: "داده‌ها حذف شدند اما حذف حساب گوگل نیازمند ورود مجدد است."
                    )
                }
            } else {
                _uiState.update { it.copy(isDeletingAccount = false) }
            }
        }
    }
}

private data class Tuple5<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E
)

private data class Quad<A, B, C, D>(
    val a: A,
    val b: B,
    val c: C,
    val d: D
)
