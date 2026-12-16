package com.turtlenook.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ParentEntity::class,
        ChildProfileEntity::class,
        SensoryPreferenceEntity::class,
        EmotionEntryEntity::class,
        CalmingActivityEntity::class,
        CalmingPlanItemEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun parentDao(): ParentDao
    abstract fun childDao(): ChildDao
    abstract fun sensoryDao(): SensoryDao
    abstract fun emotionDao(): EmotionDao
    abstract fun activityDao(): ActivityDao

    companion object {
        const val NAME = "turtlenook.db"

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME)
                // Phase 1 has a single schema version. Add real Migrations before changing it
                // after release, so families never lose their data on update.
                .build()
    }
}
