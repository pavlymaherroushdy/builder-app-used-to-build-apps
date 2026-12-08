package com.example.data

import com.example.model.AppProject
import java.util.UUID

object ProjectFactory {

    fun createBlankProject(title: String = "مشروع جديد"): AppProject {
        val now = System.currentTimeMillis()
        return AppProject(
            id = "proj_${UUID.randomUUID().toString().take(8)}",
            title = title.trim().ifBlank { "مشروع جديد" },
            description = "",
            canvasBgHex = 0xFF0F172A,
            elements = emptyList(),
            stateVars = emptyList(),
            createdAtMillis = now,
            updatedAtMillis = now
        )
    }
}
