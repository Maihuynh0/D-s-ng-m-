package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.AutomationProfileEntity
import com.example.data.model.ExecutionLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AutomationDao {
  @Query("SELECT * FROM automation_profile WHERE id = 1")
  fun observeProfile(): Flow<AutomationProfileEntity?>

  @Query("SELECT * FROM automation_profile WHERE id = 1")
  suspend fun getProfileOnce(): AutomationProfileEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProfile(profile: AutomationProfileEntity)

  @Query("SELECT * FROM execution_logs ORDER BY timestamp DESC LIMIT 100")
  fun observeLogs(): Flow<List<ExecutionLogEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLog(log: ExecutionLogEntity)

  @Query("DELETE FROM execution_logs")
  suspend fun clearLogs()
}
