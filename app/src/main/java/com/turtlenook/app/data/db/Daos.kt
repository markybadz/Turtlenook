package com.turtlenook.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ParentDao {
    @Query("SELECT * FROM parent ORDER BY id LIMIT 1")
    suspend fun getParent(): ParentEntity?

    @Query("SELECT * FROM parent ORDER BY id LIMIT 1")
    fun observeParent(): Flow<ParentEntity?>

    @Insert
    suspend fun insert(parent: ParentEntity): Long

    @Update
    suspend fun update(parent: ParentEntity)
}

@Dao
interface ChildDao {
    @Query("SELECT * FROM child_profile WHERE parent_id = :parentId ORDER BY created_at")
    fun observeChildren(parentId: Long): Flow<List<ChildProfileEntity>>

    @Query("SELECT * FROM child_profile WHERE parent_id = :parentId ORDER BY created_at")
    suspend fun getChildren(parentId: Long): List<ChildProfileEntity>

    /** Scoped by parent so a profile can only be read by the parent who owns it. */
    @Query("SELECT * FROM child_profile WHERE id = :childId AND parent_id = :parentId")
    fun observeChild(parentId: Long, childId: Long): Flow<ChildProfileEntity?>

    @Query("SELECT * FROM child_profile WHERE id = :childId AND parent_id = :parentId")
    suspend fun getChild(parentId: Long, childId: Long): ChildProfileEntity?

    @Insert
    suspend fun insert(child: ChildProfileEntity): Long

    @Update
    suspend fun update(child: ChildProfileEntity)

    @Query("DELETE FROM child_profile WHERE id = :childId AND parent_id = :parentId")
    suspend fun delete(parentId: Long, childId: Long): Int
}

@Dao
interface SensoryDao {
    @Query("SELECT * FROM sensory_preference WHERE child_id = :childId")
    fun observe(childId: Long): Flow<SensoryPreferenceEntity?>

    @Query("SELECT * FROM sensory_preference WHERE child_id = :childId")
    suspend fun get(childId: Long): SensoryPreferenceEntity?

    @Upsert
    suspend fun upsert(pref: SensoryPreferenceEntity)
}

@Dao
interface EmotionDao {
    @Insert
    suspend fun insert(entry: EmotionEntryEntity): Long

    @Query(
        "SELECT * FROM emotion_entry WHERE child_id = :childId AND created_at >= :since " +
            "ORDER BY created_at DESC"
    )
    fun observeSince(childId: Long, since: Long): Flow<List<EmotionEntryEntity>>

    @Query(
        "SELECT * FROM emotion_entry WHERE child_id = :childId AND created_at BETWEEN :from AND :to " +
            "ORDER BY created_at"
    )
    suspend fun between(childId: Long, from: Long, to: Long): List<EmotionEntryEntity>

    @Query("DELETE FROM emotion_entry WHERE id = :entryId AND child_id = :childId")
    suspend fun delete(childId: Long, entryId: Long)

    /** Retention limit: old check-ins are removed automatically (data minimisation). */
    @Query("DELETE FROM emotion_entry WHERE created_at < :before")
    suspend fun deleteOlderThan(before: Long): Int
}

@Dao
interface ActivityDao {
    @Query("SELECT COUNT(*) FROM calming_activity WHERE photo_uri = :uri")
    suspend fun countByPhoto(uri: String): Int

    @Query("SELECT COUNT(*) FROM calming_activity WHERE seed_key = :seedKey")
    suspend fun countBySeedKey(seedKey: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(activities: List<CalmingActivityEntity>): List<Long>

    /** Refreshes a built-in activity's wording after an app update. Never touches parents' own activities. */
    @Query(
        "UPDATE calming_activity SET title = :title, child_text = :childText, parent_tip = :parentTip, " +
            "emoji = :emoji, category = :category, interactive_kind = :interactiveKind " +
            "WHERE seed_key = :seedKey AND owner_parent_id IS NULL"
    )
    suspend fun updateBuiltIn(
        seedKey: String,
        title: String,
        childText: String,
        parentTip: String,
        emoji: String,
        category: String,
        interactiveKind: String,
    ): Int

    @Insert
    suspend fun insert(activity: CalmingActivityEntity): Long

    @Update
    suspend fun update(activity: CalmingActivityEntity)

    @Delete
    suspend fun delete(activity: CalmingActivityEntity)

    @Query("SELECT * FROM calming_activity WHERE id = :id")
    suspend fun getById(id: Long): CalmingActivityEntity?

    /** Built-ins plus this parent's own activities. */
    @Query("SELECT * FROM calming_activity WHERE owner_parent_id IS NULL OR owner_parent_id = :parentId")
    suspend fun getVisibleTo(parentId: Long): List<CalmingActivityEntity>

    @Query(
        "SELECT a.*, p.enabled AS enabled, p.sort_order AS sort_order " +
            "FROM calming_activity a INNER JOIN calming_plan_item p ON p.activity_id = a.id " +
            "WHERE p.child_id = :childId ORDER BY p.sort_order"
    )
    fun observePlan(childId: Long): Flow<List<PlanActivity>>

    @Query("SELECT * FROM calming_plan_item WHERE child_id = :childId ORDER BY sort_order")
    suspend fun getPlanItems(childId: Long): List<CalmingPlanItemEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlanItems(items: List<CalmingPlanItemEntity>)

    @Upsert
    suspend fun upsertPlanItems(items: List<CalmingPlanItemEntity>)

    @Query("UPDATE calming_plan_item SET enabled = :enabled WHERE child_id = :childId AND activity_id = :activityId")
    suspend fun setEnabled(childId: Long, activityId: Long, enabled: Boolean)

    @Transaction
    suspend fun reorder(childId: Long, orderedActivityIds: List<Long>) {
        val current = getPlanItems(childId).associateBy { it.activityId }
        val updated = orderedActivityIds.mapIndexedNotNull { index, id ->
            current[id]?.copy(sortOrder = index)
        }
        upsertPlanItems(updated)
    }
}

@Dao
interface VideoDao {
    @Query("SELECT * FROM calm_video WHERE child_id = :childId ORDER BY created_at")
    fun observe(childId: Long): Flow<List<CalmVideoEntity>>

    @Query("SELECT COUNT(*) FROM calm_video WHERE child_id = :childId")
    suspend fun count(childId: Long): Int

    @Query("SELECT COUNT(*) FROM calm_video WHERE uri = :uri")
    suspend fun countByUri(uri: String): Int

    @Insert
    suspend fun insert(video: CalmVideoEntity): Long

    @Query("DELETE FROM calm_video WHERE id = :videoId AND child_id = :childId")
    suspend fun delete(childId: Long, videoId: Long): Int
}

@Dao
interface CalmEventDao {
    @Insert
    suspend fun insert(event: CalmEventEntity): Long

    @Query("SELECT * FROM calm_event WHERE child_id = :childId AND created_at BETWEEN :from AND :to ORDER BY created_at")
    suspend fun between(childId: Long, from: Long, to: Long): List<CalmEventEntity>

    @Query("DELETE FROM calm_event WHERE created_at < :before")
    suspend fun deleteOlderThan(before: Long): Int
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routine_step WHERE child_id = :childId ORDER BY sort_order")
    fun observe(childId: Long): Flow<List<RoutineStepEntity>>

    @Query("SELECT * FROM routine_step WHERE child_id = :childId ORDER BY sort_order")
    suspend fun get(childId: Long): List<RoutineStepEntity>

    @Insert
    suspend fun insertAll(steps: List<RoutineStepEntity>)

    @Upsert
    suspend fun upsertAll(steps: List<RoutineStepEntity>)

    @Query("DELETE FROM routine_step WHERE id = :id AND child_id = :childId")
    suspend fun delete(childId: Long, id: Long)
}

@Dao
interface NeedDao {
    @Query("SELECT * FROM need_button WHERE child_id = :childId ORDER BY sort_order")
    fun observe(childId: Long): Flow<List<NeedButtonEntity>>

    @Query("SELECT * FROM need_button WHERE child_id = :childId ORDER BY sort_order")
    suspend fun get(childId: Long): List<NeedButtonEntity>

    @Query("SELECT COUNT(*) FROM need_button WHERE photo_uri = :uri")
    suspend fun countByPhoto(uri: String): Int

    @Insert
    suspend fun insertAll(items: List<NeedButtonEntity>)

    @Upsert
    suspend fun upsertAll(items: List<NeedButtonEntity>)

    @Query("DELETE FROM need_button WHERE id = :id AND child_id = :childId")
    suspend fun delete(childId: Long, id: Long)
}

@Dao
interface FirstThenDao {
    @Query("SELECT * FROM first_then WHERE child_id = :childId")
    fun observe(childId: Long): Flow<FirstThenEntity?>

    @Upsert
    suspend fun upsert(item: FirstThenEntity)

    @Query("UPDATE first_then SET first_done = :done WHERE child_id = :childId")
    suspend fun setDone(childId: Long, done: Boolean)

    @Query("SELECT COUNT(*) FROM first_then WHERE first_photo = :uri OR then_photo = :uri")
    suspend fun countByPhoto(uri: String): Int
}

@Dao
interface EpisodeDao {
    @Query("SELECT * FROM episode WHERE child_id = :childId ORDER BY created_at DESC")
    fun observe(childId: Long): Flow<List<EpisodeEntity>>

    @Upsert
    suspend fun upsert(item: EpisodeEntity)

    @Query("DELETE FROM episode WHERE id = :id AND child_id = :childId")
    suspend fun delete(childId: Long, id: Long)

    @Query("DELETE FROM episode WHERE created_at < :before")
    suspend fun deleteOlderThan(before: Long): Int
}
