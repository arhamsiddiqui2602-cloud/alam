package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [UserProfile::class, LevelProgress::class, GameRun::class],
    version = 1,
    exportSchema = false
)
abstract class JewelDatabase : RoomDatabase() {
    abstract fun jewelDao(): JewelDao

    companion object {
        @Volatile
        private var instance: JewelDatabase? = null

        fun getInstance(context: Context): JewelDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    JewelDatabase::class.java,
                    "jewel_quest.db"
                ).build().also { instance = it }
            }
        }
    }
}
