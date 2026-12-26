package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DeskFileEntity::class, DeskFolderEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class DeskDatabase : RoomDatabase() {
    abstract fun deskDao(): DeskDao

    companion object {
        @Volatile
        private var INSTANCE: DeskDatabase? = null

        fun getInstance(context: Context): DeskDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DeskDatabase::class.java,
                    "mmj_core_desk_27.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
