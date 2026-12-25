package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.models.AnalysisRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AnalysisDao {
    @Query("SELECT * FROM analyses ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AnalysisRecordEntity>>

    @Query("SELECT * FROM analyses ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<AnalysisRecordEntity>

    @Query("SELECT * FROM analyses WHERE analysisType = :type ORDER BY createdAt DESC")
    fun observeByType(type: String): Flow<List<AnalysisRecordEntity>>

    @Query("SELECT * FROM analyses WHERE customerId = :customerId ORDER BY createdAt DESC")
    fun observeByCustomer(customerId: Long): Flow<List<AnalysisRecordEntity>>

    @Query("SELECT COUNT(*) FROM analyses")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: AnalysisRecordEntity): Long

    @Delete
    suspend fun delete(record: AnalysisRecordEntity)

    @Query("DELETE FROM analyses")
    suspend fun deleteAll()
}
