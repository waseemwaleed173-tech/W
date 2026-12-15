package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoJobDao {
    @Query("SELECT * FROM video_jobs ORDER BY createdAt DESC")
    fun observeAllJobs(): Flow<List<VideoJobEntity>>

    @Query("SELECT * FROM video_jobs WHERE id = :id LIMIT 1")
    fun observeJob(id: String): Flow<VideoJobEntity?>

    @Query("SELECT * FROM video_jobs WHERE id = :id LIMIT 1")
    suspend fun getJob(id: String): VideoJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJob(job: VideoJobEntity)

    @Query("DELETE FROM video_jobs WHERE id = :id")
    suspend fun deleteJob(id: String)
}
