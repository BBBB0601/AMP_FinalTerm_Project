package com.example.myapplication.model

import androidx.annotation.StringRes
import com.example.myapplication.R
import java.util.Locale
import kotlin.math.roundToInt

enum class MeasurementUnit(val label: String) {
    CM("cm"),
    INCH("inch");

    companion object {
        private const val CM_PER_INCH = 2.54f

        fun fromLabel(label: String?): MeasurementUnit {
            return entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: CM
        }

        fun cmToDisplay(cm: Float, unit: MeasurementUnit): Float {
            return when (unit) {
                CM -> cm
                INCH -> cm / CM_PER_INCH
            }
        }

        fun displayToCm(value: Float, unit: MeasurementUnit): Float {
            return when (unit) {
                CM -> value
                INCH -> value * CM_PER_INCH
            }
        }

        fun formatValue(cm: Float, unit: MeasurementUnit): String {
            val converted = cmToDisplay(cm, unit)
            return if (unit == CM && kotlin.math.abs(converted - converted.roundToInt()) < 0.05f) {
                converted.roundToInt().toString()
            } else {
                String.format(Locale.US, "%.1f", converted)
            }
        }

        fun formatWithUnit(cm: Float, unit: MeasurementUnit): String {
            return "${formatValue(cm, unit)}${unit.label}"
        }
    }
}

enum class AppLanguage(
    val displayName: String,
    val subLabel: String,
    val localeTag: String
) {
    KO("한국어", "Korean", "ko"),
    EN("English", "English", "en");

    fun toLocale(): Locale {
        return when (this) {
            KO -> Locale.KOREAN
            EN -> Locale.ENGLISH
        }
    }

    companion object {
        fun fromDisplayName(name: String?): AppLanguage {
            return entries.firstOrNull { it.displayName == name || it.localeTag == name } ?: KO
        }
    }
}

data class FurnitureConfig(
    val name: String,
    val widthCm: Float,
    val depthCm: Float,
    val heightCm: Float,
    val isNew: Boolean = true,
    val modelPath: String? = null
) {
    val widthM: Float get() = widthCm / 100f
    val depthM: Float get() = depthCm / 100f
    val heightM: Float get() = heightCm / 100f

    fun isValid(): Boolean {
        return name.isNotBlank() &&
            widthCm in MIN_DIM_CM..MAX_DIM_CM &&
            depthCm in MIN_DIM_CM..MAX_DIM_CM &&
            heightCm in MIN_DIM_CM..MAX_DIM_CM
    }

    fun toUnityJson(): String {
        val escapedName = escapeJson(name.trim())
        val baseFields = String.format(
            Locale.US,
            """"name":"%s","width":%.4f,"depth":%.4f,"height":%.4f,"unit":"meter"""",
            escapedName,
            widthM,
            depthM,
            heightM
        )
        return if (!modelPath.isNullOrBlank()) {
            """{$baseFields,"modelPath":"${escapeJson(modelPath.trim())}"}"""
        } else {
            "{$baseFields}"
        }
    }

    private fun escapeJson(raw: String): String = buildString {
        for (ch in raw) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    companion object {
        const val MIN_DIM_CM = 10f
        const val MAX_DIM_CM = 300f
    }
}

data class FurniturePreset(
    @param:StringRes val nameResId: Int,
    val fallbackName: String,
    val w: Float,
    val d: Float,
    val h: Float,
    val isFeatured: Boolean = true
)

val PRESETS = listOf(
    FurniturePreset(R.string.preset_desk, "책상", 120f, 60f, 75f, isFeatured = true),
    FurniturePreset(R.string.preset_drawer, "3단 서랍장", 80f, 40f, 90f, isFeatured = true),
    FurniturePreset(R.string.preset_fridge, "소형 냉장고", 47f, 50f, 85f, isFeatured = true)
)

val ALL_PRESETS = PRESETS + listOf(
    FurniturePreset(R.string.preset_bed, "슈퍼싱글 침대", 110f, 200f, 45f, isFeatured = false),
    FurniturePreset(R.string.preset_wardrobe, "원룸 옷장", 80f, 55f, 180f, isFeatured = false),
    FurniturePreset(R.string.preset_table, "2인 식탁", 90f, 70f, 74f, isFeatured = false)
)

enum class RoomOccupancyLevel {
    COMFORTABLE,
    MODERATE,
    TIGHT
}

data class LayoutMetrics(
    val roomAreaM2: Float,
    val totalAreaM2: Float,
    val totalVolumeM3: Float,
    val occupancyRatePercent: Float,
    val level: RoomOccupancyLevel
) {
    companion object {
        const val DEFAULT_STUDIO_AREA_M2 = 12.0f

        fun calculate(
            furnitureList: List<FurnitureEntity>,
            roomAreaM2: Float = DEFAULT_STUDIO_AREA_M2
        ): LayoutMetrics {
            val totalAreaM2 = furnitureList.sumOf {
                (it.widthCm / 100.0) * (it.depthCm / 100.0)
            }.toFloat()

            val totalVolumeM3 = furnitureList.sumOf {
                (it.widthCm / 100.0) * (it.depthCm / 100.0) * (it.heightCm / 100.0)
            }.toFloat()

            val safeRoomArea = roomAreaM2.coerceAtLeast(1f)
            val occupancyRate = ((totalAreaM2 / safeRoomArea) * 100f).coerceIn(0f, 100f)

            val level = when {
                occupancyRate <= 30f -> RoomOccupancyLevel.COMFORTABLE
                occupancyRate <= 50f -> RoomOccupancyLevel.MODERATE
                else -> RoomOccupancyLevel.TIGHT
            }

            return LayoutMetrics(
                roomAreaM2 = safeRoomArea,
                totalAreaM2 = totalAreaM2,
                totalVolumeM3 = totalVolumeM3,
                occupancyRatePercent = occupancyRate,
                level = level
            )
        }
    }
}

object LayoutPlacementHelper {
    const val PLAN_CANVAS_WIDTH_DP = 280f
    const val PLAN_CANVAS_HEIGHT_DP = 290f

    fun blockSizeDp(widthCm: Float, depthCm: Float): Pair<Float, Float> {
        val blockW = (widthCm * 0.65f).coerceIn(58f, 160f)
        val blockH = (depthCm * 0.65f).coerceIn(36f, 120f)
        return blockW to blockH
    }

    fun clampOffset(xDp: Float, yDp: Float, widthCm: Float, depthCm: Float): Pair<Float, Float> {
        val (blockW, blockH) = blockSizeDp(widthCm, depthCm)
        val maxX = (PLAN_CANVAS_WIDTH_DP - blockW - 8f).coerceAtLeast(8f)
        val maxY = (PLAN_CANVAS_HEIGHT_DP - blockH - 22f).coerceAtLeast(12f)
        return xDp.coerceIn(8f, maxX) to yDp.coerceIn(14f, maxY)
    }

    fun computeNextOffset(
        existing: List<FurnitureEntity>,
        widthCm: Float,
        depthCm: Float
    ): Pair<Float, Float> {
        val index = existing.size
        val col = index % 2
        val row = (index / 2) % 3
        val rawX = 16f + col * 116f
        val rawY = 20f + row * 78f
        return clampOffset(rawX, rawY, widthCm, depthCm)
    }
}
