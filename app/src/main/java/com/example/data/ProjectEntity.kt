package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val payloadJson: String,
    val updatedAtMillis: Long
)
