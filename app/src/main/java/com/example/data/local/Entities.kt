package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminder_configs")
data class ReminderConfigEntity(
    @PrimaryKey val appointmentId: String,
    val minutesBefore: Int
)
