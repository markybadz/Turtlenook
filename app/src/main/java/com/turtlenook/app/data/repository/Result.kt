package com.turtlenook.app.data.repository

/** Small result type so screens can show friendly messages instead of crashing. */
sealed interface Outcome<out T> {
    data class Ok<T>(val value: T) : Outcome<T>
    data class Error(val message: String) : Outcome<Nothing>
}

suspend fun <T> safeCall(friendlyMessage: String, block: suspend () -> T): Outcome<T> =
    try {
        Outcome.Ok(block())
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        android.util.Log.e("Turtlenook", friendlyMessage, e)
        Outcome.Error(friendlyMessage)
    }
