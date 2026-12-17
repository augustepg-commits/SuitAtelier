package com.example.data.remote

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

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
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

fun mensajeAmigableFirestore(error: Throwable, respaldo: String): String {
    val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    val rawMessage = firestoreError?.message ?: error.message.orEmpty()
    return when {
        rawMessage.contains("Quota exceeded", ignoreCase = true) ->
            "Se alcanzó el límite diario de respaldo en la nube. Intenta nuevamente mañana."
        firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "No tienes permiso para acceder a este respaldo. Verifica tu sesión de Google."
        firestoreError?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
            firestoreError?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "Sin conexión estable a internet. Tu respaldo se intentará de nuevo al reconectar."
        firestoreError?.code == FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "Tu sesión de Google expiró. Vuelve a iniciar sesión para sincronizar."
        else -> respaldo
    }
}
