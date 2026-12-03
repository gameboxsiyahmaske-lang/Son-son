package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderConfigDao {
    @Query("SELECT * FROM reminder_configs")
    fun observeAll(): Flow<List<ReminderConfigEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: ReminderConfigEntity)

    @Query("DELETE FROM reminder_configs WHERE appointmentId = :appointmentId")
    suspend fun deleteByAppointmentId(appointmentId: String)
}
