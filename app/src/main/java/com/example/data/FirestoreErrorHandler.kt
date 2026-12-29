package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun formatFirestoreError(error: Throwable, fallback: String = "تعذر الاتصال بقاعدة البيانات"): String {
    val causes = generateSequence(error) { it.cause }
    val fsError = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    if (fsError != null) {
        val hintAr = when (fsError.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> "صلاحية الوصول مرفوضة — تحقق من تسجيل الدخول وقواعد Firestore"
            FirebaseFirestoreException.Code.UNAVAILABLE -> "لا يوجد اتصال بـ Firebase — تحقق من الإنترنت أو إعداد قاعدة البيانات"
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> "انتهت مهلة الاتصال بالخادم"
            FirebaseFirestoreException.Code.NOT_FOUND -> "قاعدة البيانات غير موجودة أو تم حذف المستند"
            FirebaseFirestoreException.Code.UNAUTHENTICATED -> "انتهت جلسة تسجيل الدخول — أعد الدخول بحساب Google"
            FirebaseFirestoreException.Code.FAILED_PRECONDITION -> "شرط غير مكتمل في إعداد Firestore"
            else -> fallback
        }
        val detail = fsError.message?.takeIf { it.isNotBlank() }?.take(140)
        return if (detail != null) {
            "$hintAr (${fsError.code.name}: $detail)"
        } else {
            "$hintAr (${fsError.code.name})"
        }
    }
    val detail = error.localizedMessage?.takeIf { it.isNotBlank() }?.take(160)
    return if (detail != null) "$fallback ($detail)" else fallback
}

