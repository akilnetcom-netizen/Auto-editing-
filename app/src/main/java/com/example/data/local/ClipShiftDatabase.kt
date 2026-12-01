package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [RenderedClipEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ClipShiftDatabase : RoomDatabase() {
    abstract fun renderedClipDao(): RenderedClipDao

    companion object {
        @Volatile
        private var INSTANCE: ClipShiftDatabase? = null

        fun getInstance(context: Context): ClipShiftDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClipShiftDatabase::class.java,
                    "clipshift.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
