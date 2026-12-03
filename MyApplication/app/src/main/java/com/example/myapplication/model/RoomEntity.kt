package com.example.myapplication.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class WallSide(val key: String) {
    BOTTOM("BOTTOM"),
    TOP("TOP"),
    LEFT("LEFT"),
    RIGHT("RIGHT"),
    NONE("NONE");

    companion object {
        fun fromKey(key: String?): WallSide {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: BOTTOM
        }
    }
}

@Entity(tableName = "room_table")
data class RoomEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val widthCm: Float = 350f,
    val depthCm: Float = 350f,
    val doorWall: String = WallSide.BOTTOM.key,
    val doorOffsetRatio: Float = 0.2f,
    val windowWall: String = WallSide.TOP.key,
    val windowOffsetRatio: Float = 0.5f,
    val createdAt: Long = System.currentTimeMillis()
) {
    val areaM2: Float get() = (widthCm / 100f) * (depthCm / 100f)

    companion object {
        const val MIN_ROOM_DIM_CM = 150f
        const val MAX_ROOM_DIM_CM = 1000f
    }
}
