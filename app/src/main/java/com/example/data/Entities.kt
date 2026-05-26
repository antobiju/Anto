package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class Project(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val synopsis: String,
    val aspectRatio: String = "16:9",
    val fps: Int = 24,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "storyboard_frames",
    foreignKeys = [
        ForeignKey(
            entity = Project::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["projectId"])]
)
data class StoryboardFrame(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val projectId: Int,
    val sequenceNumber: Int,
    val drawingData: String = "", // Serialized list of strokes/paths for vector sketchpad
    val dialogue: String = "",
    val description: String = "",
    val shotType: String = "Medium Shot",
    val cameraMovement: String = "Static",
    val durationMs: Long = 2000L,
    val transitionType: String = "Cut",
    val audioPreset: String = "Silence",
    val audioVolume: Float = 0.5f
)
