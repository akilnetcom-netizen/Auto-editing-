package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "rendered_clips")
data class RenderedClipEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val sourceName: String,
    val outputPath: String,
    val galleryUri: String? = null,
    val presetName: String,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val renderTimeMs: Long,
    val width: Int,
    val height: Int,
    val appliedEditsSummary: String,
    val createdAtMillis: Long
)
