package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ReminderConfigEntity::class],
    version = 2,
    exportSchema = false
)
abstract class RaksDatabase : RoomDatabase() {
    abstract fun reminderConfigDao(): ReminderConfigDao

    companion object {
        @Volatile
        private var INSTANCE: RaksDatabase? = null

        fun getInstance(context: Context): RaksDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RaksDatabase::class.java,
                    "raks_barber_local.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
