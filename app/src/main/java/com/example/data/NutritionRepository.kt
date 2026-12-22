package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.ChatMessage
import com.example.domain.ClinicalPlan
import com.example.domain.CoachLink
import com.example.domain.CustomSportEntry
import com.example.domain.CustomSwapEntry
import com.example.domain.DailyLog
import com.example.domain.HealthScoreBreakdown
import com.example.domain.RemoteAppConfig
import com.example.domain.UserFeedback
import com.example.domain.UserProfile
import com.example.domain.WeightEntry
import java.security.MessageDigest
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

private val VALID_STRATEGIES = setOf("recomp_cut", "fast_loss", "lean_bulk", "health_maintain")
private val VALID_GENDERS = setOf("male", "female")
private val VALID_SOURCES = setOf("gemini", "offline", "swap", "coach", "user")

class NutritionRepository(context: Context) {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("کاربر وارد حساب نشده است.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun daysCollection(uid: String) = userDoc(uid).collection("days")
    private fun weightsCollection(uid: String) = userDoc(uid).collection("weights")
    private fun groceryCollection(uid: String) = userDoc(uid).collection("grocery")
    private fun messagesCollection(uid: String) = userDoc(uid).collection("messages")
    private fun customSportsCollection(uid: String) = userDoc(uid).collection("customSports")
    private fun customSwapsCollection(uid: String) = userDoc(uid).collection("customSwaps")
    private fun feedbackCollection(uid: String) = userDoc(uid).collection("feedback")
    private fun coachLinksCollection() = db.collection("coachLinks")

    fun safeDocId(prefix: String, rawKey: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(rawKey.trim().lowercase().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(24)
        return "${prefix}_$digest"
    }

    fun observeProfile(uid: String): Flow<UserProfile?> = callbackFlow {
        val registration = userDoc(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val profile = if (snapshot != null && snapshot.exists()) {
                snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            trySend(profile)
        }
        awaitClose { registration.remove() }
    }

    suspend fun saveProfile(profile: UserProfile): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        val docRef = userDoc(uid)
        return try {
            val safeName = profile.name.trim().ifBlank { "ورزشکار" }.take(80)
            val safeGender = if (profile.gender in VALID_GENDERS) profile.gender else "male"
            val safeStrategy = if (profile.strategy in VALID_STRATEGIES) profile.strategy else "recomp_cut"
            val safeWorkoutDays = profile.workoutDays.take(7)

            val mutableFields = mapOf<String, Any?>(
                "name" to safeName,
                "gender" to safeGender,
                "age" to profile.age.coerceIn(10, 100),
                "height" to profile.height.coerceIn(100.0, 250.0),
                "currentWeight" to profile.currentWeight.coerceIn(30.0, 250.0),
                "targetWeight" to profile.targetWeight.coerceIn(30.0, 250.0),
                "sportId" to profile.sportId.take(60),
                "sportName" to profile.sportName.take(120),
                "sportType" to profile.sportType.take(120),
                "sportMultiplier" to profile.sportMultiplier.coerceIn(1.0, 2.5),
                "preFuel" to profile.preFuel.take(400),
                "postFuel" to profile.postFuel.take(400),
                "alertText" to profile.alertText.take(400),
                "hybridSport" to profile.hybridSport,
                "hybridSummary" to profile.hybridSummary.take(400),
                "workoutDays" to safeWorkoutDays,
                "workoutScheduleText" to profile.workoutScheduleText.take(200),
                "workoutTimeText" to profile.workoutTimeText.take(40),
                "workoutAlertTime" to profile.workoutAlertTime.take(40),
                "workoutIntensityKey" to profile.workoutIntensityKey.take(40),
                "workoutIntensityText" to profile.workoutIntensityText.take(200),
                "healthConditionKey" to profile.healthConditionKey.take(40),
                "healthConditionText" to profile.healthConditionText.take(250),
                "strategy" to safeStrategy,
                "darkTheme" to profile.darkTheme,
                "coachMode" to profile.coachMode,
                "coachUid" to profile.coachUid.take(128),
                "calorieOffset" to profile.calorieOffset.coerceIn(-600, 600),
                "proteinOffset" to profile.proteinOffset.coerceIn(-60, 60),
                "carbsOffset" to profile.carbsOffset.coerceIn(-120, 120),
                "fatsOffset" to profile.fatsOffset.coerceIn(-40, 40),
                "mealSimplificationNote" to profile.mealSimplificationNote.take(400),
                "lastCalibrationDate" to profile.lastCalibrationDate.take(20),
                "lastCalibrationSummary" to profile.lastCalibrationSummary.take(600),
                "onboardingCompleted" to profile.onboardingCompleted,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (snap.exists()) {
                    tx.update(docRef, mutableFields)
                } else {
                    val createMap = mutableFields.toMutableMap().apply {
                        put("userId", uid)
                        put("createdAt", FieldValue.serverTimestamp())
                    }
                    tx.set(docRef, createMap)
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.WRITE, path), e))
        }
    }

    suspend fun patchProfileFields(fields: Map<String, Any>): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.UPDATE, path), e))
        }
    }

    fun observeDays(uid: String): Flow<Map<String, DailyLog>> = callbackFlow {
        val registration = daysCollection(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val map = mutableMapOf<String, DailyLog>()
                snapshot?.documents?.forEach { doc ->
                    val log = doc.toObject(DailyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (log != null) {
                        val key = log.date.ifBlank { doc.id }
                        map[key] = log
                    }
                }
                trySend(map)
            }
        awaitClose { registration.remove() }
    }

    suspend fun toggleMeal(date: String, mealId: String): Result<Pair<List<String>, Int>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/days/$date"
        val docRef = daysCollection(uid).document(date)
        return try {
            val updatedState = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val currentWater = if (snap.exists()) (snap.getLong("water") ?: 0L).toInt().coerceIn(0, 40) else 0
                val currentEaten = if (snap.exists()) {
                    @Suppress("UNCHECKED_CAST")
                    (snap.get("eaten") as? List<String>).orEmpty()
                } else {
                    emptyList()
                }
                val newEaten = if (mealId in currentEaten) {
                    currentEaten.filterNot { it == mealId }
                } else {
                    (currentEaten + mealId).distinct().take(10)
                }
                if (snap.exists()) {
                    tx.update(
                        docRef,
                        mapOf(
                            "eaten" to newEaten,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "date" to date,
                            "water" to currentWater,
                            "eaten" to newEaten,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                Pair(newEaten, currentWater)
            }.await()
            Result.success(updatedState)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.WRITE, path), e))
        }
    }

    suspend fun setWater(date: String, targetCups: Int): Result<Pair<List<String>, Int>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val clamped = targetCups.coerceIn(0, 40)
        val path = "users/$uid/days/$date"
        val docRef = daysCollection(uid).document(date)
        return try {
            val updatedState = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val currentEaten = if (snap.exists()) {
                    @Suppress("UNCHECKED_CAST")
                    (snap.get("eaten") as? List<String>).orEmpty()
                } else {
                    emptyList()
                }
                if (snap.exists()) {
                    tx.update(
                        docRef,
                        mapOf(
                            "water" to clamped,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "date" to date,
                            "water" to clamped,
                            "eaten" to currentEaten,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                Pair(currentEaten, clamped)
            }.await()
            Result.success(updatedState)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.WRITE, path), e))
        }
    }

    fun observeWeights(uid: String): Flow<List<WeightEntry>> = callbackFlow {
        val registration = weightsCollection(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.mapNotNull { it.toObject(WeightEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    ?.sortedWith(compareBy({ it.date }, { it.createdAt?.seconds ?: 0L }))
                    .orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun addWeight(date: String, weight: Double, note: String = ""): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/weights"
        return try {
            val safeWeight = weight.coerceIn(30.0, 250.0)
            val data = mutableMapOf<String, Any>(
                "userId" to uid,
                "date" to date,
                "weight" to safeWeight,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (note.isNotBlank()) {
                data["note"] = note.trim().take(200)
            }
            weightsCollection(uid).add(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.CREATE, path), e))
        }
    }

    fun observeGrocery(uid: String): Flow<Map<String, Boolean>> = callbackFlow {
        val registration = groceryCollection(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val result = mutableMapOf<String, Boolean>()
                snapshot?.documents?.forEach { doc ->
                    val key = doc.getString("itemKey") ?: doc.id
                    val checked = doc.getBoolean("checked") ?: false
                    result[key] = checked
                }
                trySend(result)
            }
        awaitClose { registration.remove() }
    }

    suspend fun setGroceryChecked(itemKey: String, checked: Boolean): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val safeKey = itemKey.take(64)
        val path = "users/$uid/grocery/$safeKey"
        val docRef = groceryCollection(uid).document(safeKey)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (snap.exists()) {
                    tx.update(
                        docRef,
                        mapOf(
                            "checked" to checked,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "itemKey" to safeKey,
                            "checked" to checked,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.WRITE, path), e))
        }
    }

    fun observeMessages(uid: String): Flow<List<ChatMessage>> = callbackFlow {
        val registration = messagesCollection(uid)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.mapNotNull { it.toObject(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun addMessage(role: String, text: String, source: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/messages"
        return try {
            val safeRole = if (role in setOf("user", "assistant", "coach")) role else "assistant"
            val safeSource = if (source in VALID_SOURCES) source else "offline"
            val safeText = text.trim().ifBlank { "..." }.take(4000)
            messagesCollection(uid).add(
                mapOf(
                    "userId" to uid,
                    "role" to safeRole,
                    "text" to safeText,
                    "source" to safeSource,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.CREATE, path), e))
        }
    }

    fun observeCoachLinks(uid: String): Flow<List<CoachLink>> = callbackFlow {
        val registration = coachLinksCollection()
            .whereEqualTo("coachUid", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.mapNotNull { it.toObject(CoachLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    ?.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun upsertAthleteCoachLink(
        coachUid: String,
        profile: UserProfile,
        plan: ClinicalPlan,
        healthScore: HealthScoreBreakdown,
        todayEatenCount: Int,
        todayWater: Int
    ): Result<Unit> {
        val athleteUid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val safeCoachUid = coachUid.trim().take(128)
        if (safeCoachUid.isBlank()) {
            return Result.failure(IllegalArgumentException("شناسه مربی نامعتبر است."))
        }
        val linkId = "${safeCoachUid}_${athleteUid}"
        val path = "coachLinks/$linkId"
        val docRef = coachLinksCollection().document(linkId)
        return try {
            val telemetry = mapOf<String, Any>(
                "athleteName" to profile.name.trim().ifBlank { "ورزشکار" }.take(80),
                "sportName" to profile.sportName.take(120),
                "currentWeight" to profile.currentWeight.coerceIn(30.0, 250.0),
                "targetWeight" to profile.targetWeight.coerceIn(30.0, 250.0),
                "targetCalories" to plan.calories.coerceIn(800, 10000),
                "targetProtein" to plan.protein.coerceIn(20, 500),
                "targetWaterCups" to plan.waterTargetCups.coerceIn(4, 30),
                "todayEatenCount" to todayEatenCount.coerceIn(0, 10),
                "todayWater" to todayWater.coerceIn(0, 40),
                "healthScore" to healthScore.overallScore.coerceIn(0, 100),
                "nutritionScore" to healthScore.nutritionScore.coerceIn(0, 25),
                "hydrationScore" to healthScore.hydrationScore.coerceIn(0, 25),
                "recoveryScore" to healthScore.recoveryScore.coerceIn(0, 25),
                "consistencyScore" to healthScore.consistencyScore.coerceIn(0, 25),
                "workoutScheduleText" to profile.workoutScheduleText.take(200),
                "healthConditionText" to profile.healthConditionText.take(250),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (snap.exists()) {
                    tx.update(docRef, telemetry)
                } else {
                    val createMap = telemetry.toMutableMap().apply {
                        put("coachUid", safeCoachUid)
                        put("athleteUid", athleteUid)
                        put("createdAt", FieldValue.serverTimestamp())
                    }
                    tx.set(docRef, createMap)
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.WRITE, path), e))
        }
    }

    suspend fun sendCoachMessage(linkId: String, message: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanMsg = message.trim().take(600)
        if (cleanMsg.isBlank()) return Result.failure(IllegalArgumentException("متن پیام خالی است."))
        val path = "coachLinks/$linkId"
        return try {
            // Update coachLinks feedback field (strictly allowed by rules for coachUid).
            coachLinksCollection().document(linkId).update(
                mapOf(
                    "lastCoachMessage" to cleanMsg,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // If self-linked coach, also mirror into chat history.
            if (linkId == "${uid}_${uid}") {
                addMessage(role = "coach", text = "پیام مربی: $cleanMsg", source = "coach")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.UPDATE, path), e))
        }
    }

    // --- Dynamic Knowledge Base: Custom Sports ---

    fun observeCustomSports(uid: String): Flow<List<CustomSportEntry>> = callbackFlow {
        val registration = customSportsCollection(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.mapNotNull { it.toObject(CustomSportEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveCustomSport(entry: CustomSportEntry): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = safeDocId("sport", entry.sportKey.ifBlank { entry.sportName })
        val path = "users/$uid/customSports/$docId"
        return try {
            customSportsCollection(uid).document(docId).set(
                mapOf(
                    "userId" to uid,
                    "sportKey" to docId.take(80),
                    "sportName" to entry.sportName.trim().ifBlank { "رشته تخصصی" }.take(120),
                    "category" to entry.category.take(160),
                    "multiplier" to entry.multiplier.coerceIn(1.1, 2.4),
                    "preFuel" to entry.preFuel.take(400),
                    "postFuel" to entry.postFuel.take(400),
                    "alert" to entry.alert.take(400),
                    "hybridSport" to entry.hybridSport,
                    "hybridSummary" to entry.hybridSummary.take(400),
                    "keywords" to entry.keywords.take(12).map { it.take(40) },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.CREATE, path), e))
        }
    }

    // --- Dynamic Knowledge Base: Custom Ingredient Swaps ---

    fun observeCustomSwaps(uid: String): Flow<List<CustomSwapEntry>> = callbackFlow {
        val registration = customSwapsCollection(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.mapNotNull { it.toObject(CustomSwapEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveCustomSwap(entry: CustomSwapEntry): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = safeDocId("swap", entry.swapKey.ifBlank { entry.name })
        val path = "users/$uid/customSwaps/$docId"
        return try {
            val safeNames = entry.swapNames.filter { it.isNotBlank() }.take(8).map { it.take(120) }
            if (safeNames.isEmpty()) return Result.failure(IllegalArgumentException("لیست جایگزین خالی است."))
            val safeNotes = entry.swapNotes.take(safeNames.size).map { it.take(200) }
            customSwapsCollection(uid).document(docId).set(
                mapOf(
                    "userId" to uid,
                    "swapKey" to docId.take(80),
                    "name" to entry.name.trim().ifBlank { "ماده غذایی" }.take(120),
                    "macros" to entry.macros.take(240),
                    "keywords" to entry.keywords.take(12).map { it.take(40) },
                    "swapNames" to safeNames,
                    "swapNotes" to safeNotes,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.CREATE, path), e))
        }
    }

    // --- Feedback Memory (Likes / Dislikes) ---

    fun observeFeedback(uid: String): Flow<Map<String, UserFeedback>> = callbackFlow {
        val registration = feedbackCollection(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val map = mutableMapOf<String, UserFeedback>()
                snapshot?.documents?.forEach { doc ->
                    val fb = doc.toObject(UserFeedback::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (fb != null) {
                        map[fb.targetKey.ifBlank { doc.id }] = fb
                    }
                }
                trySend(map)
            }
        awaitClose { registration.remove() }
    }

    suspend fun setFeedback(
        targetType: String,
        rawKey: String,
        label: String,
        sentiment: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val safeType = if (targetType == "doctor") "doctor" else "swap"
        val safeSentiment = if (sentiment == "dislike") "dislike" else "like"
        val docId = safeDocId("fb_$safeType", rawKey)
        val path = "users/$uid/feedback/$docId"
        val docRef = feedbackCollection(uid).document(docId)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (snap.exists()) {
                    tx.update(
                        docRef,
                        mapOf(
                            "label" to label.trim().ifBlank { "گزینه" }.take(160),
                            "sentiment" to safeSentiment,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "targetType" to safeType,
                            "targetKey" to docId.take(128),
                            "label" to label.trim().ifBlank { "گزینه" }.take(160),
                            "sentiment" to safeSentiment,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.WRITE, path), e))
        }
    }

    suspend fun clearFeedback(targetType: String, rawKey: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val safeType = if (targetType == "doctor") "doctor" else "swap"
        val docId = safeDocId("fb_$safeType", rawKey)
        val path = "users/$uid/feedback/$docId"
        return try {
            feedbackCollection(uid).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.DELETE, path), e))
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            val collections = listOf(
                daysCollection(uid),
                weightsCollection(uid),
                groceryCollection(uid),
                messagesCollection(uid),
                customSportsCollection(uid),
                customSwapsCollection(uid),
                feedbackCollection(uid)
            )
            for (col in collections) {
                val snap = col.get().await()
                if (!snap.isEmpty) {
                    val chunks = snap.documents.chunked(400)
                    for (chunk in chunks) {
                        val batch = db.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                }
            }

            val athleteLinks = coachLinksCollection()
                .whereEqualTo("athleteUid", uid)
                .get()
                .await()
            if (!athleteLinks.isEmpty) {
                val chunks = athleteLinks.documents.chunked(400)
                for (chunk in chunks) {
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }

            userDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.DELETE, path), e))
        }
    }

    fun observeRemoteConfig(): Flow<RemoteAppConfig?> = callbackFlow {
        val registration = db.collection("appConfig").document("global")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    // Fail open cleanly: keep default local config if remote doc/rules unavailable
                    trySend(null)
                    return@addSnapshotListener
                }
                val config = if (snapshot != null && snapshot.exists()) {
                    snapshot.toObject(RemoteAppConfig::class.java)
                } else {
                    null
                }
                trySend(config)
            }
        awaitClose { registration.remove() }
    }
}

