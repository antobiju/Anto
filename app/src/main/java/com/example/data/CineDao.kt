package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CineDao {
    @Query("SELECT * FROM projects ORDER BY createdAt DESC")
    fun getAllProjects(): Flow<List<Project>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: Int): Project?

    @Query("SELECT * FROM storyboard_frames WHERE projectId = :projectId ORDER BY sequenceNumber ASC")
    fun getFramesForProject(projectId: Int): Flow<List<StoryboardFrame>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: Project): Long

    @Update
    suspend fun updateProject(project: Project)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFrame(frame: StoryboardFrame): Long

    @Update
    suspend fun updateFrame(frame: StoryboardFrame)

    @Delete
    suspend fun deleteFrame(frame: StoryboardFrame)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: Int)

    @Query("DELETE FROM storyboard_frames WHERE id = :id")
    suspend fun deleteFrameById(id: Int)
}
