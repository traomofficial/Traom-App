package com.example.data.firestore

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

const val GENERIC_USER_ERROR_MESSAGE = "Something went wrong. Please try again."

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

object FirestoreQuotaGuard {
  const val FRIENDLY_QUOTA_EXHAUSTED_MESSAGE =
    "Something went wrong. Please try again shortly."

  private const val COOLDOWN_MILLIS = 10 * 60_000L

  @Volatile
  private var cooldownUntilMillis: Long = 0L

  fun isQuotaExhaustedError(error: Throwable?): Boolean {
    if (error == null) return false
    val causes = generateSequence(error) { it.cause }
    return causes.any { cause ->
      (cause is FirebaseFirestoreException &&
        cause.code == FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED) ||
        cause.message?.contains("RESOURCE_EXHAUSTED", ignoreCase = true) == true ||
        cause.message?.contains("Quota limit exceeded", ignoreCase = true) == true ||
        cause.message?.contains("Quota exceeded", ignoreCase = true) == true
    }
  }

  fun recordIfQuotaExhausted(error: Throwable?): Boolean {
    if (!isQuotaExhaustedError(error)) return false
    cooldownUntilMillis = System.currentTimeMillis() + COOLDOWN_MILLIS
    return true
  }

  fun markWriteSucceeded() {
    cooldownUntilMillis = 0L
  }

  fun isWriteCooldownActive(): Boolean = System.currentTimeMillis() < cooldownUntilMillis
}

private val TECHNICAL_ERROR_MARKERS =
  listOf(
    "PERMISSION_DENIED",
    "UNAVAILABLE",
    "UNAUTHENTICATED",
    "FAILED_PRECONDITION",
    "RESOURCE_EXHAUSTED",
    "DEADLINE_EXCEEDED",
    "INVALID_ARGUMENT",
    "NOT_FOUND",
    "ALREADY_EXISTS",
    "ABORTED",
    "INTERNAL:",
    "firestore",
    "firebase",
    "googleapis",
    "app check",
    "appcheck",
    "attestation",
    "exception",
    "nullpointer",
    "illegalstate",
    "illegalargument",
    "socket",
    "ssl",
    "tls",
    "http://",
    "https://",
    "json",
    "com.google.",
    "java.",
    "kotlin.",
    "android.",
    "default_web_client_id",
    "credential",
    "stacktrace",
    "requires an index",
    "cloud write rejected",
    "cloud sync failed",
  )

fun isSafeUserFacingMessage(message: String?): Boolean {
  val trimmed = message?.trim().orEmpty()
  if (trimmed.isEmpty() || trimmed.length > 140) return false
  if (trimmed.contains('\n') || trimmed.contains('\r')) return false
  val lower = trimmed.lowercase()
  return TECHNICAL_ERROR_MARKERS.none { marker -> lower.contains(marker.lowercase()) }
}

fun sanitizeUserErrorMessage(
  raw: String?,
  fallback: String = GENERIC_USER_ERROR_MESSAGE,
): String {
  val cleanFallback =
    if (isSafeUserFacingMessage(fallback)) fallback.trim() else GENERIC_USER_ERROR_MESSAGE
  return if (isSafeUserFacingMessage(raw)) raw!!.trim() else cleanFallback
}

fun handleFirestoreError(
  exception: Throwable,
  operationType: OperationType,
  path: String?,
  auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull(),
): String {
  FirestoreQuotaGuard.recordIfQuotaExhausted(exception)

  val causes = generateSequence(exception) { it.cause }
  val rootError =
    causes.firstOrNull { it is FirebaseFirestoreException }
      ?: causes.firstOrNull { it !is CancellationException }
      ?: exception

  val errorInfoJson =
    JSONObject().apply {
      put("code", (rootError as? FirebaseFirestoreException)?.code?.name ?: rootError.javaClass.simpleName)
      put("operationType", operationType.value)
      put("authenticated", auth?.currentUser != null)
      if (BuildConfig.DEBUG) {
        put("path", path)
        put("error", rootError.message ?: rootError.toString())
      }
    }

  val jsonString = errorInfoJson.toString()
  if (BuildConfig.DEBUG) {
    Log.e("FirestoreError", "Firestore Error: $jsonString")
  }
  return jsonString
}

fun unwrapFirestoreMessage(
  error: Throwable,
  fallback: String = GENERIC_USER_ERROR_MESSAGE,
): String {
  if (FirestoreQuotaGuard.recordIfQuotaExhausted(error)) {
    return FirestoreQuotaGuard.FRIENDLY_QUOTA_EXHAUSTED_MESSAGE
  }
  val causes = generateSequence(error) { it.cause }.toList()
  if (causes.any { it is FirebaseFirestoreException || it is IOException || it is SecurityException }) {
    return GENERIC_USER_ERROR_MESSAGE
  }
  if (error is IllegalArgumentException || error is IllegalStateException) {
    val candidate = error.message?.trim()
    if (isSafeUserFacingMessage(candidate)) {
      return candidate!!
    }
  }
  return GENERIC_USER_ERROR_MESSAGE
}
