package com.example.myapplication.model

import androidx.annotation.StringRes
import com.example.myapplication.R
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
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

data class RoomTemplate(
    @param:StringRes val labelResId: Int,
    val widthCm: Float,
    val depthCm: Float
)

val ROOM_TEMPLATES = listOf(
    RoomTemplate(R.string.room_template_studio, 350f, 350f),
    RoomTemplate(R.string.room_template_bedroom, 400f, 380f),
    RoomTemplate(R.string.room_template_living, 500f, 420f)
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
        const val DEFAULT_STUDIO_AREA_M2 = 12.25f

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
    const val PLAN_CANVAS_HEIGHT_DP = 280f
    private const val MARGIN_DP = 8f

    data class RectBox(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        fun overlapArea(other: RectBox): Float {
            val xOverlap = max(0f, min(right, other.right) - max(left, other.left))
            val yOverlap = max(0f, min(bottom, other.bottom) - max(top, other.top))
            return xOverlap * yOverlap
        }
    }

    fun roomCanvasSizeDp(
        room: RoomEntity,
        maxWidthDp: Float = PLAN_CANVAS_WIDTH_DP,
        maxHeightDp: Float = PLAN_CANVAS_HEIGHT_DP
    ): Pair<Float, Float> {
        val safeW = room.widthCm.coerceAtLeast(100f)
        val safeD = room.depthCm.coerceAtLeast(100f)
        val aspect = (safeW / safeD).coerceIn(0.45f, 2.2f)
        var outW = maxWidthDp
        var outH = outW / aspect
        if (outH > maxHeightDp) {
            outH = maxHeightDp
            outW = outH * aspect
        }
        return outW to outH
    }

    fun blockSizeDp(
        widthCm: Float,
        depthCm: Float,
        room: RoomEntity = RoomEntity(name = "기본"),
        canvasWidthDp: Float = PLAN_CANVAS_WIDTH_DP,
        canvasHeightDp: Float = PLAN_CANVAS_HEIGHT_DP,
        rotationDeg: Int = 0
    ): Pair<Float, Float> {
        val effW = if (rotationDeg % 180 == 90) depthCm else widthCm
        val effD = if (rotationDeg % 180 == 90) widthCm else depthCm
        val maxW = (canvasWidthDp - MARGIN_DP * 2).coerceAtLeast(42f)
        val maxH = (canvasHeightDp - MARGIN_DP * 2).coerceAtLeast(32f)
        val rawW = (effW / room.widthCm.coerceAtLeast(100f)) * canvasWidthDp
        val rawH = (effD / room.depthCm.coerceAtLeast(100f)) * canvasHeightDp
        return rawW.coerceIn(42f.coerceAtMost(maxW), maxW) to rawH.coerceIn(32f.coerceAtMost(maxH), maxH)
    }

    fun clampOffset(
        xDp: Float,
        yDp: Float,
        widthCm: Float,
        depthCm: Float,
        room: RoomEntity = RoomEntity(name = "기본"),
        canvasWidthDp: Float = PLAN_CANVAS_WIDTH_DP,
        canvasHeightDp: Float = PLAN_CANVAS_HEIGHT_DP,
        rotationDeg: Int = 0
    ): Pair<Float, Float> {
        val (blockW, blockH) = blockSizeDp(widthCm, depthCm, room, canvasWidthDp, canvasHeightDp, rotationDeg)
        val maxX = (canvasWidthDp - blockW - MARGIN_DP).coerceAtLeast(MARGIN_DP)
        val maxY = (canvasHeightDp - blockH - MARGIN_DP).coerceAtLeast(MARGIN_DP)
        return xDp.coerceIn(MARGIN_DP, maxX) to yDp.coerceIn(MARGIN_DP, maxY)
    }

    fun doorClearanceRect(
        room: RoomEntity,
        canvasWidthDp: Float,
        canvasHeightDp: Float
    ): RectBox? {
        val wall = WallSide.fromKey(room.doorWall)
        if (wall == WallSide.NONE) return null

        val ratio = room.doorOffsetRatio.coerceIn(0.1f, 0.9f)
        val doorWidthDp = ((90f / room.widthCm.coerceAtLeast(100f)) * canvasWidthDp).coerceIn(36f, 80f)
        val clearanceDepthDp = ((70f / room.depthCm.coerceAtLeast(100f)) * canvasHeightDp).coerceIn(28f, 65f)
        val doorHeightSideDp = ((90f / room.depthCm.coerceAtLeast(100f)) * canvasHeightDp).coerceIn(36f, 80f)
        val clearanceSideWidthDp = ((70f / room.widthCm.coerceAtLeast(100f)) * canvasWidthDp).coerceIn(28f, 65f)

        return when (wall) {
            WallSide.BOTTOM -> {
                val center = (canvasWidthDp * ratio).coerceIn(doorWidthDp / 2f, canvasWidthDp - doorWidthDp / 2f)
                RectBox(center - doorWidthDp / 2f, canvasHeightDp - clearanceDepthDp, center + doorWidthDp / 2f, canvasHeightDp)
            }
            WallSide.TOP -> {
                val center = (canvasWidthDp * ratio).coerceIn(doorWidthDp / 2f, canvasWidthDp - doorWidthDp / 2f)
                RectBox(center - doorWidthDp / 2f, 0f, center + doorWidthDp / 2f, clearanceDepthDp)
            }
            WallSide.LEFT -> {
                val center = (canvasHeightDp * ratio).coerceIn(doorHeightSideDp / 2f, canvasHeightDp - doorHeightSideDp / 2f)
                RectBox(0f, center - doorHeightSideDp / 2f, clearanceSideWidthDp, center + doorHeightSideDp / 2f)
            }
            WallSide.RIGHT -> {
                val center = (canvasHeightDp * ratio).coerceIn(doorHeightSideDp / 2f, canvasHeightDp - doorHeightSideDp / 2f)
                RectBox(canvasWidthDp - clearanceSideWidthDp, center - doorHeightSideDp / 2f, canvasWidthDp, center + doorHeightSideDp / 2f)
            }
            WallSide.NONE -> null
        }
    }

    /**
     * 기존 가구들과 출입문 동선 영역을 피해 비어 있는 최적 좌표(dp)를 계산합니다.
     */
    fun findSmartPlacementOffset(
        room: RoomEntity,
        existing: List<FurnitureEntity>,
        widthCm: Float,
        depthCm: Float,
        rotationDeg: Int = 0
    ): Pair<Float, Float> {
        val (canvasW, canvasH) = roomCanvasSizeDp(room)
        val (blockW, blockH) = blockSizeDp(widthCm, depthCm, room, canvasW, canvasH, rotationDeg)

        val occupiedBoxes = existing.map { item ->
            val (w, h) = blockSizeDp(item.widthCm, item.depthCm, room, canvasW, canvasH, item.rotationDeg)
            val (clampedX, clampedY) = clampOffset(item.xOffsetDp, item.yOffsetDp, item.widthCm, item.depthCm, room, canvasW, canvasH, item.rotationDeg)
            RectBox(clampedX - 4f, clampedY - 4f, clampedX + w + 4f, clampedY + h + 4f)
        }
        val doorBox = doorClearanceRect(room, canvasW, canvasH)

        val maxX = (canvasW - blockW - MARGIN_DP).coerceAtLeast(MARGIN_DP)
        val maxY = (canvasH - blockH - MARGIN_DP).coerceAtLeast(MARGIN_DP)
        val step = 12f

        var bestX = MARGIN_DP
        var bestY = MARGIN_DP
        var bestScore = Float.MAX_VALUE

        var y = MARGIN_DP
        while (y <= maxY + 0.5f) {
            var x = MARGIN_DP
            while (x <= maxX + 0.5f) {
                val candidate = RectBox(x, y, x + blockW, y + blockH)
                val furnitureOverlap = occupiedBoxes.sumOf { candidate.overlapArea(it).toDouble() }.toFloat()
                val doorOverlap = doorBox?.let { candidate.overlapArea(it) } ?: 0f
                val totalPenalty = furnitureOverlap * 2f + doorOverlap
                if (totalPenalty == 0f) {
                    return x.coerceIn(MARGIN_DP, maxX) to y.coerceIn(MARGIN_DP, maxY)
                }
                if (totalPenalty < bestScore) {
                    bestScore = totalPenalty
                    bestX = x.coerceIn(MARGIN_DP, maxX)
                    bestY = y.coerceIn(MARGIN_DP, maxY)
                }
                x += step
            }
            y += step
        }

        return bestX to bestY
    }

    fun computeNextOffset(
        existing: List<FurnitureEntity>,
        widthCm: Float,
        depthCm: Float
    ): Pair<Float, Float> {
        return findSmartPlacementOffset(
            room = RoomEntity(name = "기본"),
            existing = existing,
            widthCm = widthCm,
            depthCm = depthCm
        )
    }
}
