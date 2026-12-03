package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val titleId: String,
    val developer: String,
    val fileUri: String?,
    val fileName: String,
    val format: String,
    val fileSizeBytes: Long,
    val coverKey: String,
    val coverFilePath: String? = null,
    val isBuiltInHomebrew: Boolean = false,
    val isFavorite: Boolean = false,
    val compatibilityNote: String = "Playable • 60 FPS",
    val lastPlayedAt: Long = 0L,
    val playtimeMinutes: Int = 0,
    val customDriverId: Long? = null,
    val customResolutionMultiplier: Float? = null,
    val customDockedMode: Boolean? = null,
    val customLayoutId: Long? = null
)

@Entity(tableName = "gpu_drivers")
data class GpuDriverEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val version: String,
    val vendor: String,
    val vulkanApiVersion: String,
    val supportedArch: String,
    val description: String,
    val sourceUri: String? = null,
    val isBuiltIn: Boolean = false,
    val isActive: Boolean = false,
    val installedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "touch_layouts")
data class TouchLayoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val globalOpacity: Float = 0.85f,
    val globalScale: Float = 1.0f,
    val hapticEnabled: Boolean = true,
    val stickDeadzone: Float = 0.12f,
    val controlsJson: String,
    val isActive: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
