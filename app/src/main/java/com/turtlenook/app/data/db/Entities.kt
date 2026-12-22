package com.turtlenook.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Phase 1 tables. Enum values are stored as their String names so the schema stays
 * readable and migration-friendly. Data minimisation: no child surname, no photo,
 * no birthday, no location, no device identifiers.
 */

@Entity(tableName = "parent")
data class ParentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "pin_hash") val pinHash: String,
    @ColumnInfo(name = "pin_salt") val pinSalt: String,
    @ColumnInfo(name = "consent_accepted_at") val consentAcceptedAt: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "child_profile",
    foreignKeys = [ForeignKey(
        entity = ParentEntity::class,
        parentColumns = ["id"],
        childColumns = ["parent_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("parent_id")],
)
data class ChildProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "parent_id") val parentId: Long,
    val nickname: String,
    /** Optional. Null means the parent chose not to share it. */
    val age: Int? = null,
    @ColumnInfo(name = "avatar_key") val avatarKey: String,
    /** e.g. "Bunny" or "blue blanket". Shown as a gentle reminder in Calm Mode. */
    @ColumnInfo(name = "comfort_object") val comfortObject: String = "",
    /** e.g. "apple slices" or "warm milk". Offered as comfort, never as a reward. Added in v2. */
    @ColumnInfo(name = "comfort_snack", defaultValue = "''") val comfortSnack: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "sensory_preference",
    foreignKeys = [ForeignKey(
        entity = ChildProfileEntity::class,
        parentColumns = ["id"],
        childColumns = ["child_id"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class SensoryPreferenceEntity(
    @PrimaryKey @ColumnInfo(name = "child_id") val childId: Long,
    @ColumnInfo(name = "sound_sensitivity") val soundSensitivity: String = "MEDIUM",
    @ColumnInfo(name = "light_sensitivity") val lightSensitivity: String = "MEDIUM",
    @ColumnInfo(name = "touch_sensitivity") val touchSensitivity: String = "MEDIUM",
    val palette: String = "SOFT_SKY",
    /** Replaces moving animations with still pictures. */
    @ColumnInfo(name = "reduce_motion") val reduceMotion: Boolean = false,
    /** Opens Calm Mode in its dimmest, simplest form. */
    @ColumnInfo(name = "quiet_mode_default") val quietModeDefault: Boolean = false,
    /** Breathing is always optional; parents can hide it completely. */
    @ColumnInfo(name = "breathing_enabled") val breathingEnabled: Boolean = true,
    @ColumnInfo(name = "breathing_pace") val breathingPace: String = "MEDIUM",
    /** On by default, but nothing plays until the child taps a sound. Parents can switch sounds off. */
    @ColumnInfo(name = "sounds_enabled") val soundsEnabled: Boolean = true,
    /** Show the "How do you feel?" row inside Calm Mode. */
    @ColumnInfo(name = "show_feelings_in_calm") val showFeelingsInCalm: Boolean = true,
    @ColumnInfo(name = "parent_notes") val parentNotes: String = "",
    /** Time limit for "Watch a favourite video", in minutes. 0 means no limit. Added in v2. */
    @ColumnInfo(name = "video_minutes", defaultValue = "0") val videoMinutes: Int = 0,
    /** Shows a "Read to me" button that speaks activity text with the phone's own voice. Added in v5. */
    @ColumnInfo(name = "read_aloud", defaultValue = "0") val readAloud: Boolean = false,
    /** "I need" buttons speak their phrase aloud. Off means visual-only. Added in v5. */
    @ColumnInfo(name = "need_voice", defaultValue = "1") val needVoice: Boolean = true,
)

@Entity(
    tableName = "emotion_entry",
    foreignKeys = [ForeignKey(
        entity = ChildProfileEntity::class,
        parentColumns = ["id"],
        childColumns = ["child_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["child_id", "created_at"])],
)
data class EmotionEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "child_id") val childId: Long,
    val emotion: String,
    @ColumnInfo(name = "feeling_size") val feelingSize: String? = null,
    @ColumnInfo(name = "selected_by") val selectedBy: String,
    val note: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "calming_activity",
    foreignKeys = [ForeignKey(
        entity = ParentEntity::class,
        parentColumns = ["id"],
        childColumns = ["owner_parent_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("owner_parent_id"), Index(value = ["seed_key"], unique = true)],
)
data class CalmingActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Null for built-in activities; set for activities a parent created. */
    @ColumnInfo(name = "owner_parent_id") val ownerParentId: Long? = null,
    /** Stable key for built-in activities so seeding is idempotent. Null for custom ones. */
    @ColumnInfo(name = "seed_key") val seedKey: String? = null,
    val title: String,
    /** One short, concrete sentence for the child. */
    @ColumnInfo(name = "child_text") val childText: String,
    @ColumnInfo(name = "parent_tip") val parentTip: String = "",
    val emoji: String,
    val category: String,
    @ColumnInfo(name = "interactive_kind") val interactiveKind: String = "NONE",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    /** The family's own picture for an activity a parent created. Added in v9. */
    @ColumnInfo(name = "photo_uri") val photoUri: String? = null,
) {
    val isBuiltIn: Boolean get() = ownerParentId == null
}

/**
 * A child's personal calming plan: which activities are switched on, and in what order.
 * This is the Phase 1 slice of the brief's CalmingPlan entity.
 */
@Entity(
    tableName = "calming_plan_item",
    primaryKeys = ["child_id", "activity_id"],
    foreignKeys = [
        ForeignKey(
            entity = ChildProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["child_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = CalmingActivityEntity::class,
            parentColumns = ["id"],
            childColumns = ["activity_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("activity_id")],
)
data class CalmingPlanItemEntity(
    @ColumnInfo(name = "child_id") val childId: Long,
    @ColumnInfo(name = "activity_id") val activityId: Long,
    val enabled: Boolean,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
)

/** Join result: an activity together with this child's setting for it. */
data class PlanActivity(
    @androidx.room.Embedded val activity: CalmingActivityEntity,
    val enabled: Boolean,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
)

/**
 * A video the parent picked from files already on this phone (the app has no internet access).
 * [uri] is a content:// URI the app holds a persisted read permission for. Added in v2.
 */
@Entity(
    tableName = "calm_video",
    foreignKeys = [ForeignKey(
        entity = ChildProfileEntity::class,
        parentColumns = ["id"],
        childColumns = ["child_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("child_id")],
)
data class CalmVideoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "child_id") val childId: Long,
    val uri: String,
    val title: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

/**
 * A light, on-device log of Calm Mode use, so a parent can share patterns with a therapist.
 * Kept for the same 90 days as check-ins. Stores the activity's title as it was, so the log still
 * reads correctly if a custom activity is later renamed or deleted. Added in v3.
 */
@Entity(
    tableName = "calm_event",
    foreignKeys = [ForeignKey(
        entity = ChildProfileEntity::class,
        parentColumns = ["id"],
        childColumns = ["child_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["child_id", "created_at"])],
)
data class CalmEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "child_id") val childId: Long,
    /** [com.turtlenook.app.domain.CalmEventKind] name. */
    val kind: String,
    @ColumnInfo(name = "activity_title") val activityTitle: String = "",
    /** [com.turtlenook.app.domain.ActivityOutcome] name, or "" for Calm Mode opens. */
    val outcome: String = "",
    @ColumnInfo(name = "duration_ms") val durationMs: Long = 0,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

/** One step of a child's picture bedtime routine. Parents reorder, hide or add steps. Added in v4. */
@Entity(
    tableName = "routine_step",
    foreignKeys = [ForeignKey(
        entity = ChildProfileEntity::class,
        parentColumns = ["id"],
        childColumns = ["child_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("child_id")],
)
data class RoutineStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "child_id") val childId: Long,
    val title: String,
    val emoji: String,
    val enabled: Boolean = true,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
)

/**
 * One "I need..." button: a picture plus a phrase the phone can say for a child who doesn't
 * (or can't right now) use words. [photoUri] is an optional picture the parent picked. Added in v5.
 */
@Entity(
    tableName = "need_button",
    foreignKeys = [ForeignKey(
        entity = ChildProfileEntity::class,
        parentColumns = ["id"],
        childColumns = ["child_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("child_id")],
)
data class NeedButtonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "child_id") val childId: Long,
    val label: String,
    val phrase: String,
    val emoji: String,
    @ColumnInfo(name = "photo_uri") val photoUri: String? = null,
    val enabled: Boolean = true,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    /** [com.turtlenook.app.domain.NeedGroup] name. Added in v6. */
    @ColumnInfo(name = "need_group", defaultValue = "BODY") val group: String = "BODY",
)

/**
 * The child's "First, then" board: one thing to do first and the thing that comes next, each with a
 * picture (emoji or the parent's own photo). One row per child. Added in v7.
 */
@Entity(
    tableName = "first_then",
    foreignKeys = [ForeignKey(
        entity = ChildProfileEntity::class,
        parentColumns = ["id"],
        childColumns = ["child_id"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class FirstThenEntity(
    @PrimaryKey @ColumnInfo(name = "child_id") val childId: Long,
    @ColumnInfo(name = "first_label") val firstLabel: String = "",
    @ColumnInfo(name = "first_emoji") val firstEmoji: String = "🪥",
    @ColumnInfo(name = "first_photo") val firstPhoto: String? = null,
    @ColumnInfo(name = "then_label") val thenLabel: String = "",
    @ColumnInfo(name = "then_emoji") val thenEmoji: String = "📖",
    @ColumnInfo(name = "then_photo") val thenPhoto: String? = null,
    @ColumnInfo(name = "first_done") val firstDone: Boolean = false,
) {
    val isSet: Boolean get() = firstLabel.isNotBlank() && thenLabel.isNotBlank()
}

/**
 * One hard moment written down by a parent or guardian, to spot patterns. [triggers] and [helped]
 * hold comma-separated [com.turtlenook.app.domain.EpisodeTrigger] / [com.turtlenook.app.domain.EpisodeHelp]
 * names. [calmMinutes] is 0 when unknown. Added in v8.
 */
@Entity(
    tableName = "episode",
    foreignKeys = [ForeignKey(
        entity = ChildProfileEntity::class,
        parentColumns = ["id"],
        childColumns = ["child_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["child_id", "created_at"])],
)
data class EpisodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "child_id") val childId: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    val triggers: String = "",
    val helped: String = "",
    @ColumnInfo(name = "calm_minutes") val calmMinutes: Int = 0,
    val note: String = "",
)
