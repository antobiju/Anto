package com.example.data

import kotlinx.coroutines.flow.Flow

class CineRepository(private val cineDao: CineDao) {
    val allProjects: Flow<List<Project>> = cineDao.getAllProjects()

    suspend fun getProjectById(id: Int): Project? = cineDao.getProjectById(id)

    fun getFramesForProject(projectId: Int): Flow<List<StoryboardFrame>> = 
        cineDao.getFramesForProject(projectId)

    suspend fun insertProject(project: Project): Long = cineDao.insertProject(project)

    suspend fun updateProject(project: Project) = cineDao.updateProject(project)

    suspend fun insertFrame(frame: StoryboardFrame): Long = cineDao.insertFrame(frame)

    suspend fun updateFrame(frame: StoryboardFrame) = cineDao.updateFrame(frame)

    suspend fun deleteFrame(frame: StoryboardFrame) = cineDao.deleteFrame(frame)

    suspend fun deleteProjectById(id: Int) = cineDao.deleteProjectById(id)

    suspend fun deleteFrameById(id: Int) = cineDao.deleteFrameById(id)
}
