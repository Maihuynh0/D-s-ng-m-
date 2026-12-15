package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AutomationProfileEntity
import com.example.data.model.ExecutionLogEntity

@Database(
  entities = [AutomationProfileEntity::class, ExecutionLogEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun automationDao(): AutomationDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "autoquest_db",
              )
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
