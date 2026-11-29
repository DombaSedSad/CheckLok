package com.geostamp.checkin.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [CheckinEntry::class], version = 1, exportSchema = false)
abstract class CheckinDatabase : RoomDatabase() {
    abstract fun dao(): CheckinDao

    companion object {
        @Volatile private var instance: CheckinDatabase? = null

        fun get(context: Context): CheckinDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CheckinDatabase::class.java,
                    "checkin.db"
                ).build().also { instance = it }
            }
    }
}
