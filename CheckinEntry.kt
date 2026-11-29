package com.geostamp.checkin.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "checkin_entries")
data class CheckinEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val latitude: Double?,
    val longitude: Double?,
    val accuracyMeters: Float?
)
