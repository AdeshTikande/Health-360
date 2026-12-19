package com.example.data

import com.google.android.gms.tasks.Task
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object GrokChatService {
    private const val FUNCTIONS_REGION = "us-central1"
    private const val FUNCTION_NAME = "chatWithGrok"

    suspend fun getHealthAdvice(
        userMessage: String,
        history: List<Pair<String, String>>
    ): String = withContext(Dispatchers.IO) {
        val chatHistory = history.takeLast(10).map { (sender, message) ->
            mapOf(
                "role" to if (sender == "user") "user" else "assistant",
                "content" to message
            )
        }
        val result = FirebaseFunctions.getInstance(FUNCTIONS_REGION)
            .getHttpsCallable(FUNCTION_NAME)
            .call(mapOf("message" to userMessage, "history" to chatHistory))
            .await()

        val response = (result.data as? Map<*, *>)?.get("response") as? String
        response?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Grok returned an empty response.")
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result ->
            if (continuation.isActive) continuation.resume(result)
        }
        addOnFailureListener { error ->
            if (continuation.isActive) continuation.resumeWithException(error)
        }
    }
}
