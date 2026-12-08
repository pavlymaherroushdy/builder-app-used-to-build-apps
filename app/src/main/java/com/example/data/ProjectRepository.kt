package com.example.data

import com.example.model.AppProject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProjectRepository(private val projectDao: ProjectDao) {

    fun observeProjects(): Flow<List<AppProject>> =
        projectDao.observeProjects().map { entities ->
            entities.mapNotNull { ProjectSerialization.projectFromJson(it.payloadJson) }
        }

    suspend fun createBlankProject(title: String): AppProject {
        val blank = ProjectFactory.createBlankProject(title)
        saveProject(blank)
        return blank
    }

    suspend fun saveProject(project: AppProject) {
        val updated = project.copy(updatedAtMillis = System.currentTimeMillis())
        projectDao.upsertProject(
            ProjectEntity(
                id = updated.id,
                title = updated.title,
                payloadJson = ProjectSerialization.projectToJson(updated),
                updatedAtMillis = updated.updatedAtMillis
            )
        )
    }

    suspend fun renameProject(project: AppProject, newTitle: String): AppProject {
        val cleaned = newTitle.trim().ifBlank { return project }
        val renamed = project.copy(title = cleaned, updatedAtMillis = System.currentTimeMillis())
        saveProject(renamed)
        return renamed
    }

    suspend fun deleteProject(projectId: String) {
        projectDao.deleteProjectById(projectId)
    }
}
