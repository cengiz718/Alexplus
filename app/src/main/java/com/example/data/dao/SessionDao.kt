package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.models.SessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY sessionDate DESC")
    fun observeAll(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions ORDER BY sessionDate DESC")
    suspend fun getAllOnce(): List<SessionEntity>

    @Query("SELECT * FROM sessions WHERE customerId = :customerId ORDER BY sessionNumber DESC, sessionDate DESC")
    fun observeByCustomer(customerId: Long): Flow<List<SessionEntity>>

    @Query("SELECT COALESCE(MAX(sessionNumber), 0) FROM sessions WHERE customerId = :customerId")
    suspend fun getMaxSessionNumber(customerId: Long): Int

    @Query("SELECT COUNT(*) FROM sessions")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sessions WHERE sessionDate >= :startOfDayMillis")
    fun observeCountSince(startOfDayMillis: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM sessions WHERE customerId = :customerId")
    fun observeCountForCustomer(customerId: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: SessionEntity): Long

    @Update
    suspend fun update(session: SessionEntity)

    @Delete
    suspend fun delete(session: SessionEntity)

    @Query("DELETE FROM sessions")
    suspend fun deleteAll()
}
