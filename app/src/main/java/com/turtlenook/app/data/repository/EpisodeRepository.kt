package com.turtlenook.app.data.repository

import com.turtlenook.app.data.db.AppDatabase
import com.turtlenook.app.data.db.EpisodeEntity
import com.turtlenook.app.domain.EpisodeSummary
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

/** Parent/guardian journal of hard moments. Stays on the device; old entries are removed after a year. */
class EpisodeRepository(db: AppDatabase) {
    private val dao = db.episodeDao()

    fun observe(childId: Long): Flow<List<EpisodeEntity>> = dao.observe(childId)

    suspend fun save(item: EpisodeEntity): Outcome<Unit> = safeCall("Could not save the entry.") {
        dao.upsert(item.copy(note = item.note.trim().take(EpisodeSummary.NOTE_MAX)))
    }

    suspend fun delete(childId: Long, id: Long) = safeCall("Could not delete the entry.") { dao.delete(childId, id) }

    suspend fun restore(item: EpisodeEntity) = safeCall("Could not restore the entry.") { dao.upsert(item) }

    suspend fun applyRetention() = safeCall("Retention cleanup failed.") {
        dao.deleteOlderThan(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(RETENTION_DAYS))
    }

    companion object {
        const val RETENTION_DAYS = 365L
    }
}
