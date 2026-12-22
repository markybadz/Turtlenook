package com.turtlenook.app.data.repository

import com.turtlenook.app.data.db.AppDatabase
import com.turtlenook.app.data.db.FirstThenEntity
import com.turtlenook.app.domain.Validation
import kotlinx.coroutines.flow.Flow

/** The child's "First, then" board: what to do first, and what comes next. */
class FirstThenRepository(db: AppDatabase) {
    private val dao = db.firstThenDao()

    fun observe(childId: Long): Flow<FirstThenEntity?> = dao.observe(childId)

    /** Returns the problem as a field-neutral code, or null when the board can be saved. */
    fun validate(first: String, then: String): Problem? = when {
        first.isBlank() || then.isBlank() -> Problem.MISSING
        first.trim().length > Validation.NEED_LABEL_MAX || then.trim().length > Validation.NEED_LABEL_MAX -> Problem.TOO_LONG
        else -> null
    }

    enum class Problem { MISSING, TOO_LONG }

    /** Saving a changed board starts it again from "First". */
    suspend fun save(item: FirstThenEntity): Outcome<Unit> {
        if (validate(item.firstLabel, item.thenLabel) != null) return Outcome.Error("invalid")
        val clean = item.copy(firstLabel = item.firstLabel.trim(), thenLabel = item.thenLabel.trim(), firstDone = false)
        return safeCall("Could not save the board.") { dao.upsert(clean) }
    }

    suspend fun setDone(childId: Long, done: Boolean) = safeCall("Could not update the board.") { dao.setDone(childId, done) }

    suspend fun photoStillUsed(uri: String): Boolean = dao.countByPhoto(uri) > 0

    companion object {
        val EMOJI_CHOICES = listOf(
            "🪥", "🧼", "👕", "👟", "🎒", "🍽️", "🛁", "🧹", "✏️", "📚", "🧩", "🚗",
            "📖", "🎮", "📺", "🛝", "🍪", "🎨", "🚲", "🧸", "🎵", "🏠", "🛌", "🫧",
        )
    }
}
