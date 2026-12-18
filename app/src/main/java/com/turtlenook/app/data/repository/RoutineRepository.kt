package com.turtlenook.app.data.repository

import androidx.room.withTransaction
import com.turtlenook.app.data.db.AppDatabase
import com.turtlenook.app.data.db.RoutineStepEntity
import com.turtlenook.app.domain.Validation
import kotlinx.coroutines.flow.Flow

/**
 * Picture bedtime routine, based on common sleep-routine guidance: short, calm, same order every night.
 * Every family's routine differs, so parents can hide, reorder and add steps.
 */
class RoutineRepository(private val db: AppDatabase) {
    private val dao = db.routineDao()

    fun observe(childId: Long): Flow<List<RoutineStepEntity>> = dao.observe(childId)

    /** Adds the starter routine the first time a child's routine is opened. */
    suspend fun ensureDefaults(childId: Long) {
        db.withTransaction {
            if (dao.get(childId).isEmpty()) {
                dao.insertAll(DEFAULTS.mapIndexed { i, (title, emoji, on) ->
                    RoutineStepEntity(childId = childId, title = title, emoji = emoji, enabled = on, sortOrder = i)
                })
            }
        }
    }

    suspend fun setEnabled(step: RoutineStepEntity, enabled: Boolean) =
        safeCall("Could not update the step.") { dao.upsertAll(listOf(step.copy(enabled = enabled))) }

    /** Moves a step one place up (delta = -1) or down (delta = 1). */
    suspend fun move(childId: Long, stepId: Long, delta: Int) = safeCall("Could not change the order.") {
        db.withTransaction {
            val list = dao.get(childId).toMutableList()
            val i = list.indexOfFirst { it.id == stepId }
            val j = i + delta
            if (i >= 0 && j in list.indices) {
                val s = list.removeAt(i)
                list.add(j, s)
                dao.upsertAll(list.mapIndexed { idx, it -> it.copy(sortOrder = idx) })
            }
        }
    }

    suspend fun add(childId: Long, title: String, emoji: String): Outcome<Unit> {
        Validation.activityTitleError(title)?.let { return Outcome.Error(it) }
        return safeCall("Could not add the step.") {
            db.withTransaction {
                val list = dao.get(childId)
                // New steps go just before "Goodnight" when it is last, so the routine still ends the same way.
                val goodnightLast = list.lastOrNull()?.title == GOODNIGHT
                val insertAt = if (goodnightLast) list.size - 1 else list.size
                val step = RoutineStepEntity(childId = childId, title = title.trim(), emoji = emoji, sortOrder = insertAt)
                val shifted = list.mapIndexed { idx, it -> if (idx >= insertAt) it.copy(sortOrder = idx + 1) else it }
                dao.upsertAll(shifted)
                dao.insertAll(listOf(step))
            }
        }
    }

    /** Renames a step, so the words match what this family says (e.g. "Bunny time" for "Comfort thing"). */
    suspend fun rename(step: RoutineStepEntity, title: String): Outcome<Unit> {
        Validation.activityTitleError(title)?.let { return Outcome.Error(it) }
        return safeCall("Could not rename the step.") { dao.upsertAll(listOf(step.copy(title = title.trim()))) }
    }

    suspend fun delete(childId: Long, stepId: Long) = safeCall("Could not delete the step.") { dao.delete(childId, stepId) }

    companion object {
        const val GOODNIGHT = "Goodnight"
        val DEFAULTS = listOf(
            Triple("Bath", "🛁", false), // optional: stimulating for some children, so off by default
            Triple("Pyjamas on", "👕", true),
            Triple("Brush teeth", "🪥", true),
            Triple("Toilet", "🚽", true),
            Triple("Lights low", "🌙", true),
            Triple("Book or quiet song", "📖", true),
            Triple("Comfort thing", "🧸", true),
            Triple(GOODNIGHT, "😴", true),
        )
        val EMOJI_CHOICES = listOf("🛁", "👕", "🪥", "🚽", "🌙", "📖", "🧸", "😴", "🥛", "🧴", "🎵", "🤗", "🙏", "💡", "🧦", "⭐")
    }
}
