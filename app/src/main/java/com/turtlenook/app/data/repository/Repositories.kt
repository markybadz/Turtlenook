package com.turtlenook.app.data.repository

import androidx.room.withTransaction
import com.turtlenook.app.data.db.AppDatabase
import com.turtlenook.app.data.db.CalmingActivityEntity
import com.turtlenook.app.data.db.CalmEventEntity
import com.turtlenook.app.data.db.CalmVideoEntity
import com.turtlenook.app.data.db.CalmingPlanItemEntity
import com.turtlenook.app.data.db.ChildProfileEntity
import com.turtlenook.app.data.db.EmotionEntryEntity
import com.turtlenook.app.data.db.ParentEntity
import com.turtlenook.app.data.db.PlanActivity
import com.turtlenook.app.data.db.SeedActivities
import com.turtlenook.app.data.db.SensoryPreferenceEntity
import com.turtlenook.app.domain.Emotion
import com.turtlenook.app.domain.FeelingSize
import com.turtlenook.app.domain.PinHasher
import com.turtlenook.app.domain.SelectedBy
import com.turtlenook.app.domain.Validation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class ParentRepository(private val db: AppDatabase) {
    private val dao = db.parentDao()

    fun observeParent(): Flow<ParentEntity?> = dao.observeParent()
    suspend fun getParent(): ParentEntity? = dao.getParent()

    suspend fun register(displayName: String, pin: String): Outcome<Long> {
        Validation.parentNameError(displayName)?.let { return Outcome.Error(it) }
        Validation.pinError(pin)?.let { return Outcome.Error(it) }
        if (dao.getParent() != null) return Outcome.Error("A parent account already exists on this device.")
        return safeCall("Could not save the parent account. Please try again.") {
            val salt = PinHasher.newSalt()
            val hash = withContext(Dispatchers.Default) { PinHasher.hash(pin, salt) }
            dao.insert(
                ParentEntity(
                    displayName = displayName.trim(),
                    pinHash = hash,
                    pinSalt = salt,
                    consentAcceptedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val parent = dao.getParent() ?: return false
        return withContext(Dispatchers.Default) { PinHasher.verify(pin, parent.pinSalt, parent.pinHash) }
    }

    suspend fun changePin(currentPin: String, newPin: String): Outcome<Unit> {
        val parent = dao.getParent() ?: return Outcome.Error("No parent account found.")
        if (!verifyPin(currentPin)) return Outcome.Error("The current PIN is not correct.")
        Validation.pinError(newPin)?.let { return Outcome.Error(it) }
        return safeCall("Could not change the PIN.") {
            val salt = PinHasher.newSalt()
            val hash = withContext(Dispatchers.Default) { PinHasher.hash(newPin, salt) }
            dao.update(parent.copy(pinHash = hash, pinSalt = salt))
        }
    }

    suspend fun rename(name: String): Outcome<Unit> {
        Validation.parentNameError(name)?.let { return Outcome.Error(it) }
        val parent = dao.getParent() ?: return Outcome.Error("No parent account found.")
        return safeCall("Could not save the name.") { dao.update(parent.copy(displayName = name.trim())) }
    }
}

class ChildRepository(private val db: AppDatabase, private val activities: ActivityRepository) {
    private val dao = db.childDao()
    private val sensory = db.sensoryDao()
    private val videos = db.videoDao()

    fun observeChildren(parentId: Long) = dao.observeChildren(parentId)
    fun observeChild(parentId: Long, childId: Long) = dao.observeChild(parentId, childId)
    suspend fun getChildren(parentId: Long) = dao.getChildren(parentId)
    suspend fun getChild(parentId: Long, childId: Long) = dao.getChild(parentId, childId)

    fun observeSensory(childId: Long): Flow<SensoryPreferenceEntity?> = sensory.observe(childId)
    suspend fun getSensory(childId: Long): SensoryPreferenceEntity =
        sensory.get(childId) ?: SensoryPreferenceEntity(childId = childId)

    /** Creates the profile, default sensory settings and starter calming plan in one transaction. */
    suspend fun createChild(
        parentId: Long,
        nickname: String,
        age: String,
        avatarKey: String,
        comfortObject: String,
        comfortSnack: String = "",
    ): Outcome<Long> {
        validate(nickname, age, comfortObject, comfortSnack)?.let { return Outcome.Error(it) }
        return safeCall("Could not save the child profile. Please try again.") {
            db.withTransaction {
                val id = dao.insert(
                    ChildProfileEntity(
                        parentId = parentId,
                        nickname = nickname.trim(),
                        age = age.trim().toIntOrNull(),
                        avatarKey = avatarKey,
                        comfortObject = comfortObject.trim(),
                        comfortSnack = comfortSnack.trim(),
                    )
                )
                sensory.upsert(SensoryPreferenceEntity(childId = id))
                activities.createStarterPlan(parentId, id)
                id
            }
        }
    }

    suspend fun updateChild(
        parentId: Long,
        childId: Long,
        nickname: String,
        age: String,
        avatarKey: String,
        comfortObject: String,
        comfortSnack: String = "",
    ): Outcome<Unit> {
        validate(nickname, age, comfortObject, comfortSnack)?.let { return Outcome.Error(it) }
        val existing = dao.getChild(parentId, childId) ?: return Outcome.Error("Profile not found.")
        return safeCall("Could not save the changes.") {
            dao.update(
                existing.copy(
                    nickname = nickname.trim(),
                    age = age.trim().toIntOrNull(),
                    avatarKey = avatarKey,
                    comfortObject = comfortObject.trim(),
                    comfortSnack = comfortSnack.trim(),
                )
            )
        }
    }

    suspend fun deleteChild(parentId: Long, childId: Long): Outcome<Unit> =
        safeCall("Could not delete the profile.") {
            // Cascading foreign keys remove sensory settings, plan and feelings history too.
            dao.delete(parentId, childId)
            Unit
        }

    suspend fun saveSensory(pref: SensoryPreferenceEntity): Outcome<Unit> {
        Validation.noteError(pref.parentNotes)?.let { return Outcome.Error(it) }
        return safeCall("Could not save sensory settings.") { sensory.upsert(pref) }
    }

    fun observeVideos(childId: Long): Flow<List<CalmVideoEntity>> = videos.observe(childId)

    /** Saves a video the parent picked on this phone. The caller must already hold a persisted read permission. */
    suspend fun addVideo(childId: Long, uri: String, title: String): Outcome<Long> {
        if (videos.count(childId) >= Validation.VIDEOS_MAX) {
            return Outcome.Error("You can add up to ${Validation.VIDEOS_MAX} videos. Remove one to add another.")
        }
        val name = title.trim().ifBlank { "Video" }.take(Validation.VIDEO_TITLE_MAX)
        return safeCall("Could not add the video.") { videos.insert(CalmVideoEntity(childId = childId, uri = uri, title = name)) }
    }

    /** Returns true when no other child still uses this video, so its read permission can be released. */
    suspend fun removeVideo(childId: Long, video: CalmVideoEntity): Outcome<Boolean> =
        safeCall("Could not remove the video.") {
            videos.delete(childId, video.id)
            videos.countByUri(video.uri) == 0
        }

    private fun validate(nickname: String, age: String, comfort: String, snack: String): String? =
        Validation.nicknameError(nickname) ?: Validation.ageError(age) ?: Validation.comfortObjectError(comfort)
            ?: Validation.comfortObjectError(snack)
}

class EmotionRepository(private val db: AppDatabase) {
    private val dao = db.emotionDao()

    suspend fun record(
        childId: Long,
        emotion: Emotion,
        size: FeelingSize?,
        selectedBy: SelectedBy,
        note: String = "",
    ): Outcome<Long> {
        Validation.noteError(note)?.let { return Outcome.Error(it) }
        return safeCall("Could not save the feeling. It is okay, you can try again.") {
            dao.insert(
                EmotionEntryEntity(
                    childId = childId,
                    emotion = emotion.name,
                    feelingSize = size?.name,
                    selectedBy = selectedBy.name,
                    note = note.trim(),
                )
            )
        }
    }

    suspend fun between(childId: Long, from: Long, to: Long): List<EmotionEntryEntity> = dao.between(childId, from, to)

    fun observeLastDays(childId: Long, days: Int): Flow<List<EmotionEntryEntity>> =
        dao.observeSince(childId, System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days.toLong()))

    suspend fun delete(childId: Long, entryId: Long) = safeCall("Could not delete the entry.") {
        dao.delete(childId, entryId)
    }

    /** Puts a just-deleted check-in back exactly as it was (same id and time), for "Undo". */
    suspend fun restore(entry: EmotionEntryEntity) = safeCall("Could not bring the entry back.") {
        dao.insert(entry)
    }

    /** Keeps only the most recent [RETENTION_DAYS] of check-ins on the device. */
    suspend fun applyRetention() = safeCall("Retention cleanup failed.") {
        dao.deleteOlderThan(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(RETENTION_DAYS))
    }

    companion object {
        const val RETENTION_DAYS = 90L
    }
}

class ActivityRepository(private val db: AppDatabase) {
    private val dao = db.activityDao()

    /** Idempotent: inserts any built-in activity that is missing (also picks up new ones after updates). */
    suspend fun ensureSeeded() {
        val seeds = SeedActivities.toEntities()
        dao.insertAll(seeds)
        // Existing installs keep their old built-in text unless it is refreshed here, so improved
        // wording reaches every family. Built-ins can't be edited by parents, so nothing is lost.
        db.withTransaction {
            seeds.forEach { a ->
                dao.updateBuiltIn(a.seedKey!!, a.title, a.childText, a.parentTip, a.emoji, a.category, a.interactiveKind)
            }
        }
    }

    fun observePlan(childId: Long): Flow<List<PlanActivity>> = dao.observePlan(childId)

    suspend fun getActivity(id: Long) = dao.getById(id)

    suspend fun createStarterPlan(parentId: Long, childId: Long) {
        ensureSeeded()
        syncPlan(parentId, childId)
    }

    /**
     * Makes sure every activity visible to this parent has a plan row for this child.
     * New rows are added at the end; existing choices are never changed.
     */
    suspend fun syncPlan(parentId: Long, childId: Long) {
        val existing = dao.getPlanItems(childId)
        val known = existing.map { it.activityId }.toSet()
        var next = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val seedOrder = SeedActivities.all.map { it.key }
        val missing = dao.getVisibleTo(parentId)
            .filter { it.id !in known }
            // Default-on activities first, then the rest in catalogue order.
            .sortedWith(
                compareByDescending<CalmingActivityEntity> { SeedActivities.isOnByDefault(it.seedKey) }
                    .thenBy { seedOrder.indexOf(it.seedKey).let { i -> if (i < 0) Int.MAX_VALUE else i } }
            )
            .map {
                CalmingPlanItemEntity(
                    childId = childId,
                    activityId = it.id,
                    enabled = SeedActivities.isOnByDefault(it.seedKey),
                    sortOrder = next++,
                )
            }
        if (missing.isNotEmpty()) dao.insertPlanItems(missing)
    }

    suspend fun setEnabled(childId: Long, activityId: Long, enabled: Boolean) =
        safeCall("Could not update the activity.") { dao.setEnabled(childId, activityId, enabled) }

    suspend fun reorder(childId: Long, orderedIds: List<Long>) =
        safeCall("Could not change the order.") { dao.reorder(childId, orderedIds) }

    /** Creates a parent's own activity, switched on and placed first for the given child. */
    suspend fun createCustom(
        parentId: Long,
        childId: Long,
        title: String,
        childText: String,
        emoji: String,
        category: String,
        photoUri: String? = null,
    ): Outcome<Long> {
        Validation.activityTitleError(title)?.let { return Outcome.Error(it) }
        Validation.activityDescriptionError(childText)?.let { return Outcome.Error(it) }
        return safeCall("Could not save the activity.") {
            db.withTransaction {
                val id = dao.insert(
                    CalmingActivityEntity(
                        ownerParentId = parentId,
                        title = title.trim(),
                        childText = childText.trim(),
                        emoji = emoji,
                        category = category,
                        photoUri = photoUri,
                    )
                )
                val items = dao.getPlanItems(childId)
                val reordered = items.map { it.copy(sortOrder = it.sortOrder + 1) }
                dao.upsertPlanItems(reordered + CalmingPlanItemEntity(childId, id, enabled = true, sortOrder = 0))
                id
            }
        }
    }

    suspend fun updateCustom(parentId: Long, activity: CalmingActivityEntity): Outcome<Unit> {
        if (activity.ownerParentId != parentId) return Outcome.Error("Built-in activities can be switched off but not edited.")
        Validation.activityTitleError(activity.title)?.let { return Outcome.Error(it) }
        Validation.activityDescriptionError(activity.childText)?.let { return Outcome.Error(it) }
        return safeCall("Could not save the activity.") {
            dao.update(activity.copy(title = activity.title.trim(), childText = activity.childText.trim()))
        }
    }

    suspend fun photoStillUsed(uri: String): Boolean = dao.countByPhoto(uri) > 0

    suspend fun deleteCustom(parentId: Long, activity: CalmingActivityEntity): Outcome<Unit> {
        if (activity.ownerParentId != parentId) return Outcome.Error("Built-in activities can be switched off but not deleted.")
        return safeCall("Could not delete the activity.") { dao.delete(activity) }
    }
}

/** Records Calm Mode use on the device only. Failures are logged and ignored: they must never disturb the child. */
class CalmEventRepository(private val db: AppDatabase) {
    private val dao = db.calmEventDao()

    suspend fun record(event: CalmEventEntity) {
        safeCall("Could not record Calm Mode use.") { dao.insert(event) }
    }

    suspend fun between(childId: Long, from: Long, to: Long): List<CalmEventEntity> = dao.between(childId, from, to)

    suspend fun applyRetention() = safeCall("Retention cleanup failed.") {
        dao.deleteOlderThan(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(EmotionRepository.RETENTION_DAYS))
    }
}

/** Erases everything on this device (used by "Forgot PIN" and "Delete all data"). */
class DataEraser(
    private val db: AppDatabase,
    private val session: SessionStore,
    private val lockout: PinLockoutStore? = null,
    private val bedtime: BedtimeProgressStore? = null,
) {
    suspend fun eraseAll(): Outcome<Unit> = safeCall("Could not erase data.") {
        withContext(Dispatchers.IO) { db.clearAllTables() }
        session.clear()
        lockout?.clear()
        bedtime?.clear()
    }
}
