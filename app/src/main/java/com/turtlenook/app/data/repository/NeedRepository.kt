package com.turtlenook.app.data.repository

import androidx.room.withTransaction
import com.turtlenook.app.data.db.AppDatabase
import com.turtlenook.app.data.db.NeedButtonEntity
import com.turtlenook.app.domain.NeedGroup
import com.turtlenook.app.domain.Validation
import kotlinx.coroutines.flow.Flow

/** The child's "I need..." picture buttons. Parents edit, hide, reorder and add their own. */
class NeedRepository(private val db: AppDatabase) {
    private val dao = db.needDao()

    fun observe(childId: Long): Flow<List<NeedButtonEntity>> = dao.observe(childId)

    suspend fun ensureDefaults(childId: Long) {
        db.withTransaction {
            if (dao.get(childId).isEmpty()) {
                dao.insertAll(DEFAULTS.mapIndexed { i, d ->
                    NeedButtonEntity(childId = childId, label = d.label, phrase = d.phrase, emoji = d.emoji, sortOrder = i, group = d.group.name)
                })
            }
        }
    }

    fun validate(label: String, phrase: String): String? = when {
        label.isBlank() -> "Please add a short label."
        label.trim().length > Validation.NEED_LABEL_MAX -> "Keep the label under ${Validation.NEED_LABEL_MAX} characters."
        phrase.trim().length > Validation.NEED_PHRASE_MAX -> "Keep the phrase under ${Validation.NEED_PHRASE_MAX} characters."
        else -> null
    }

    /** Saves a new (id 0) or edited button. A blank phrase is spoken as the label. */
    suspend fun save(item: NeedButtonEntity): Outcome<Unit> {
        validate(item.label, item.phrase)?.let { return Outcome.Error(it) }
        val clean = item.copy(label = item.label.trim(), phrase = item.phrase.trim().ifBlank { item.label.trim() })
        return safeCall("Could not save the button.") {
            db.withTransaction {
                if (clean.id == 0L) {
                    val next = dao.get(clean.childId).size
                    dao.insertAll(listOf(clean.copy(sortOrder = next)))
                } else {
                    dao.upsertAll(listOf(clean))
                }
            }
        }
    }

    suspend fun setEnabled(item: NeedButtonEntity, enabled: Boolean) =
        safeCall("Could not update the button.") { dao.upsertAll(listOf(item.copy(enabled = enabled))) }

    suspend fun move(childId: Long, id: Long, delta: Int) = safeCall("Could not change the order.") {
        db.withTransaction {
            val list = dao.get(childId).toMutableList()
            val i = list.indexOfFirst { it.id == id }
            val j = i + delta
            if (i >= 0 && j in list.indices) {
                list.add(j, list.removeAt(i))
                dao.upsertAll(list.mapIndexed { idx, it -> it.copy(sortOrder = idx) })
            }
        }
    }

    /** Returns true when the deleted button's photo is no longer used, so its permission can be released. */
    suspend fun delete(item: NeedButtonEntity): Outcome<Boolean> = safeCall("Could not delete the button.") {
        dao.delete(item.childId, item.id)
        item.photoUri != null && dao.countByPhoto(item.photoUri) == 0
    }

    suspend fun photoStillUsed(uri: String): Boolean = dao.countByPhoto(uri) > 0

    data class Default(val label: String, val phrase: String, val emoji: String, val group: NeedGroup = NeedGroup.BODY)

    companion object {
        val DEFAULTS = listOf(
            Default("Toilet", "I need the toilet.", "🚽"),
            Default("Drink", "I want a drink of water.", "💧"),
            Default("Food", "I'm hungry.", "🍎"),
            Default("Break", "I need a break.", "⏸️"),
            Default("Help", "I need help.", "🙋", NeedGroup.PEOPLE),
            Default("Hug", "I would like a hug.", "🤗", NeedGroup.PEOPLE),
            Default("Too loud", "It's too loud.", "🙉"),
            Default("Stop", "Stop, please.", "✋", NeedGroup.PEOPLE),
            Default("Hurts", "Something hurts.", "🤕"),
            Default("Tired", "I'm tired.", "😴"),
            Default("Yes", "Yes.", "👍", NeedGroup.ANSWER),
            Default("No", "No.", "👎", NeedGroup.ANSWER),
        )
        val EMOJI_CHOICES = listOf(
            "🚽", "💧", "🍎", "⏸️", "🙋", "🤗", "🙉", "✋", "🤕", "😴", "👍", "👎",
            "🥶", "🥵", "🏠", "🚗", "📺", "🎵", "🧸", "🛝", "🫂", "🙈", "❓", "❤️",
        )
    }
}
