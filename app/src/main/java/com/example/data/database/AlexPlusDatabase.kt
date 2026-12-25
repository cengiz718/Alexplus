package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.dao.AnalysisDao
import com.example.data.dao.CustomerDao
import com.example.data.dao.ReportDao
import com.example.data.dao.SessionDao
import com.example.data.dao.SystemDao
import com.example.data.models.AnalysisRecordEntity
import com.example.data.models.AppNotificationEntity
import com.example.data.models.AuditLogEntity
import com.example.data.models.BodyZoneLogEntity
import com.example.data.models.CustomerEntity
import com.example.data.models.ReportEntity
import com.example.data.models.SessionEntity

@Database(
    entities = [
        CustomerEntity::class,
        SessionEntity::class,
        AnalysisRecordEntity::class,
        ReportEntity::class,
        AppNotificationEntity::class,
        BodyZoneLogEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AlexPlusDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun sessionDao(): SessionDao
    abstract fun analysisDao(): AnalysisDao
    abstract fun reportDao(): ReportDao
    abstract fun systemDao(): SystemDao

    companion object {
        @Volatile
        private var INSTANCE: AlexPlusDatabase? = null

        fun getInstance(context: Context): AlexPlusDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AlexPlusDatabase::class.java,
                    "alex_plus_laser_local.db"
                )
                    .fallbackToDestructiveMigration(false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
