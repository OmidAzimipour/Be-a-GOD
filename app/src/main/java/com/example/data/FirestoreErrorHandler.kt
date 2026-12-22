package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String
): String {
    val auth = Firebase.auth
    val user = auth.currentUser

    val providerInfo = JSONArray().apply {
        user?.providerData?.forEach { info ->
            put(
                JSONObject().apply {
                    put("providerId", info.providerId)
                    put("displayName", info.displayName ?: JSONObject.NULL)
                    put("email", info.email ?: JSONObject.NULL)
                }
            )
        }
    }

    val errorJson = JSONObject().apply {
        put("error", exception.message ?: exception.javaClass.simpleName)
        put("operationType", operationType.name)
        put("path", path)
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", user?.uid ?: JSONObject.NULL)
                put("email", user?.email ?: JSONObject.NULL)
                put("emailVerified", user?.isEmailVerified ?: false)
                put("providerInfo", providerInfo)
            }
        )
    }

    Log.e("FirestoreError", errorJson.toString(), exception)

    val fsCode = generateSequence(exception) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
        ?.code

    return when (fsCode) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "دسترسی ابری مجاز نیست. لطفاً وضعیت ورود به حساب گوگل را بررسی کنید."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "ارتباط با سرور ابری موقتاً قطع است. اتصال اینترنت را بررسی کنید."
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "زمان انتظار برای ذخیره ابری به پایان رسید. دوباره تلاش کنید."
        FirebaseFirestoreException.Code.NOT_FOUND ->
            "اطلاعات مورد نظر در فضای ابری پیدا نشد."
        else ->
            "خطا در همگام‌سازی ابری. لطفاً دوباره تلاش کنید."
    }
}
