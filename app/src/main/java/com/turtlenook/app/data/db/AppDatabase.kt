package com.turtlenook.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ParentEntity::class,
        ChildProfileEntity::class,
        SensoryPreferenceEntity::class,
        EmotionEntryEntity::class,
        CalmingActivityEntity::class,
        CalmingPlanItemEntity::class,
        CalmVideoEntity::class,
        CalmEventEntity::class,
        RoutineStepEntity::class,
        NeedButtonEntity::class,
        FirstThenEntity::class,
        EpisodeEntity::class,
    ],
    version = 9,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun parentDao(): ParentDao
    abstract fun childDao(): ChildDao
    abstract fun sensoryDao(): SensoryDao
    abstract fun emotionDao(): EmotionDao
    abstract fun activityDao(): ActivityDao
    abstract fun videoDao(): VideoDao
    abstract fun calmEventDao(): CalmEventDao
    abstract fun routineDao(): RoutineDao
    abstract fun needDao(): NeedDao
    abstract fun firstThenDao(): FirstThenDao
    abstract fun episodeDao(): EpisodeDao

    companion object {
        const val NAME = "turtlenook.db"

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME)
                // Always add a real Migration when the schema changes, so families never lose data on update.
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                .build()

        /** v2: comfort snack, video time limit, and the parent's chosen on-device videos. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `child_profile` ADD COLUMN `comfort_snack` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `sensory_preference` ADD COLUMN `video_minutes` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `calm_video` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `child_id` INTEGER NOT NULL, " +
                        "`uri` TEXT NOT NULL, `title` TEXT NOT NULL, `created_at` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`child_id`) REFERENCES `child_profile`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_calm_video_child_id` ON `calm_video` (`child_id`)")
            }
        }

        /** v3: on-device log of Calm Mode use for the therapist report. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `calm_event` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `child_id` INTEGER NOT NULL, " +
                        "`kind` TEXT NOT NULL, `activity_title` TEXT NOT NULL, `outcome` TEXT NOT NULL, " +
                        "`duration_ms` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`child_id`) REFERENCES `child_profile`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_calm_event_child_id_created_at` ON `calm_event` (`child_id`, `created_at`)"
                )
            }
        }

        /** v4: picture bedtime routine steps. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `routine_step` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `child_id` INTEGER NOT NULL, " +
                        "`title` TEXT NOT NULL, `emoji` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `sort_order` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`child_id`) REFERENCES `child_profile`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_routine_step_child_id` ON `routine_step` (`child_id`)")
            }
        }

        /** v5: read-aloud and "I need" voice settings, and the "I need" buttons. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `sensory_preference` ADD COLUMN `read_aloud` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `sensory_preference` ADD COLUMN `need_voice` INTEGER NOT NULL DEFAULT 1")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `need_button` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `child_id` INTEGER NOT NULL, " +
                        "`label` TEXT NOT NULL, `phrase` TEXT NOT NULL, `emoji` TEXT NOT NULL, `photo_uri` TEXT, " +
                        "`enabled` INTEGER NOT NULL, `sort_order` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`child_id`) REFERENCES `child_profile`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_need_button_child_id` ON `need_button` (`child_id`)")
            }
        }

        /** v6: "I need" buttons get a group (body, people, quick answers). Starter buttons are sorted in. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `need_button` ADD COLUMN `need_group` TEXT NOT NULL DEFAULT 'BODY'")
                db.execSQL("UPDATE `need_button` SET `need_group` = 'PEOPLE' WHERE `label` IN ('Help', 'Hug', 'Stop')")
                db.execSQL("UPDATE `need_button` SET `need_group` = 'ANSWER' WHERE `label` IN ('Yes', 'No')")
            }
        }

        /** v7: the "First, then" board. */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `first_then` (" +
                        "`child_id` INTEGER NOT NULL, `first_label` TEXT NOT NULL, `first_emoji` TEXT NOT NULL, `first_photo` TEXT, " +
                        "`then_label` TEXT NOT NULL, `then_emoji` TEXT NOT NULL, `then_photo` TEXT, `first_done` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`child_id`), " +
                        "FOREIGN KEY(`child_id`) REFERENCES `child_profile`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
            }
        }

        /** v8: the parents'/guardians' episode journal. */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `episode` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `child_id` INTEGER NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, `triggers` TEXT NOT NULL, `helped` TEXT NOT NULL, " +
                        "`calm_minutes` INTEGER NOT NULL, `note` TEXT NOT NULL, " +
                        "FOREIGN KEY(`child_id`) REFERENCES `child_profile`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_episode_child_id_created_at` ON `episode` (`child_id`, `created_at`)")
            }
        }

        /** v9: parents can give their own activities a family photo. */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `calming_activity` ADD COLUMN `photo_uri` TEXT")
            }
        }
    }
}
