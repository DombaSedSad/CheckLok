package com.geostamp.checkin.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CheckinDao {
    @Insert
    suspend fun insert(entry: CheckinEntry)

    @Query("SELECT * FROM checkin_entries ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<CheckinEntry>>

    @Query("SELECT * FROM checkin_entries ORDER BY timestampMillis DESC")
    suspend fun getAllOnce(): List<CheckinEntry>
}
