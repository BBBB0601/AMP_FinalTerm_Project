package com.example.myapplication

import com.example.myapplication.model.AppLanguage
import com.example.myapplication.model.FurnitureConfig
import com.example.myapplication.model.FurnitureEntity
import com.example.myapplication.model.LayoutMetrics
import com.example.myapplication.model.LayoutPlacementHelper
import com.example.myapplication.model.MeasurementUnit
import com.example.myapplication.model.RoomEntity
import com.example.myapplication.model.RoomOccupancyLevel
import com.example.myapplication.model.WallSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FurnitureModelsTest {

    @Test
    fun furnitureConfig_toUnityJson_matchesContract() {
        val config = FurnitureConfig(
            name = "원목 단독 책상",
            widthCm = 120f,
            depthCm = 60f,
            heightCm = 75f,
            isNew = true
        )

        assertTrue(config.isValid())
        assertEquals(1.20f, config.widthM, 0.001f)
        assertEquals(0.60f, config.depthM, 0.001f)
        assertEquals(0.75f, config.heightM, 0.001f)

        val json = config.toUnityJson()
        assertTrue(json.contains(""""name":"원목 단독 책상""""))
        assertTrue(json.contains(""""width":1.2000"""))
        assertTrue(json.contains(""""depth":0.6000"""))
        assertTrue(json.contains(""""height":0.7500"""))
        assertTrue(json.contains(""""unit":"meter""""))
    }

    @Test
    fun furnitureConfig_validation_rejectsBlankNameAndOutOfRangeDims() {
        assertFalse(FurnitureConfig("", 120f, 60f, 75f).isValid())
        assertFalse(FurnitureConfig("책상", 9f, 60f, 75f).isValid())
        assertFalse(FurnitureConfig("책상", 120f, 301f, 75f).isValid())
        assertTrue(FurnitureConfig("최소", 10f, 10f, 10f).isValid())
        assertTrue(FurnitureConfig("최대", 300f, 300f, 300f).isValid())
    }

    @Test
    fun measurementUnit_cmAndInchConversion_roundTripsAccurately() {
        val inches = MeasurementUnit.cmToDisplay(127f, MeasurementUnit.INCH)
        assertEquals(50f, inches, 0.05f)
        val backToCm = MeasurementUnit.displayToCm(inches, MeasurementUnit.INCH)
        assertEquals(127f, backToCm, 0.05f)
        assertEquals("120", MeasurementUnit.formatValue(120f, MeasurementUnit.CM))
        assertEquals("47.2inch", MeasurementUnit.formatWithUnit(120f, MeasurementUnit.INCH))
    }

    @Test
    fun layoutMetrics_calculatesOccupancyLevelsCorrectly() {
        val smallDesk = FurnitureEntity(name = "책상", widthCm = 120f, depthCm = 60f, heightCm = 75f)
        val comfortable = LayoutMetrics.calculate(listOf(smallDesk))
        assertEquals(0.72f, comfortable.totalAreaM2, 0.01f)
        assertEquals(0.54f, comfortable.totalVolumeM3, 0.01f)
        assertEquals(RoomOccupancyLevel.COMFORTABLE, comfortable.level)

        val bigBed = FurnitureEntity(name = "침대", widthCm = 200f, depthCm = 200f, heightCm = 50f)
        val moderate = LayoutMetrics.calculate(listOf(bigBed))
        assertEquals(RoomOccupancyLevel.MODERATE, moderate.level)

        val tight = LayoutMetrics.calculate(listOf(bigBed, bigBed))
        assertEquals(RoomOccupancyLevel.TIGHT, tight.level)
    }

    @Test
    fun layoutPlacementHelper_computesDistinctClampedOffsets() {
        val first = LayoutPlacementHelper.computeNextOffset(emptyList(), 120f, 60f)
        val existing = listOf(
            FurnitureEntity(
                id = 1,
                name = "책상",
                widthCm = 120f,
                depthCm = 60f,
                heightCm = 75f,
                xOffsetDp = first.first,
                yOffsetDp = first.second
            )
        )
        val second = LayoutPlacementHelper.computeNextOffset(existing, 80f, 40f)
        assertNotEquals(first, second)
        assertTrue(second.first >= 8f)
        assertTrue(second.second >= 8f)
    }

    @Test
    fun appLanguage_containsOnlyKoreanAndEnglishMvp() {
        assertEquals(2, AppLanguage.entries.size)
        assertEquals(AppLanguage.KO, AppLanguage.fromDisplayName("한국어"))
        assertEquals(AppLanguage.EN, AppLanguage.fromDisplayName("English"))
        assertEquals(AppLanguage.KO, AppLanguage.fromDisplayName("日本語"))
    }

    @Test
    fun smartPlacement_avoidsExistingFurnitureAndDoorClearance() {
        val room = RoomEntity(
            id = 1,
            name = "안방",
            widthCm = 400f,
            depthCm = 400f,
            doorWall = WallSide.BOTTOM.key,
            doorOffsetRatio = 0.2f
        )
        val (canvasW, canvasH) = LayoutPlacementHelper.roomCanvasSizeDp(room)
        val first = LayoutPlacementHelper.findSmartPlacementOffset(room, emptyList(), 120f, 60f)
        val existing = listOf(
            FurnitureEntity(
                id = 1,
                name = "책상",
                widthCm = 120f,
                depthCm = 60f,
                heightCm = 75f,
                xOffsetDp = first.first,
                yOffsetDp = first.second,
                roomId = 1
            )
        )
        val second = LayoutPlacementHelper.findSmartPlacementOffset(room, existing, 110f, 200f)

        val (w1, h1) = LayoutPlacementHelper.blockSizeDp(120f, 60f, room, canvasW, canvasH)
        val (w2, h2) = LayoutPlacementHelper.blockSizeDp(110f, 200f, room, canvasW, canvasH)
        val box1 = LayoutPlacementHelper.RectBox(first.first, first.second, first.first + w1, first.second + h1)
        val box2 = LayoutPlacementHelper.RectBox(second.first, second.second, second.first + w2, second.second + h2)
        assertEquals(0f, box1.overlapArea(box2), 0.01f)

        val doorBox = LayoutPlacementHelper.doorClearanceRect(room, canvasW, canvasH)!!
        assertEquals(0f, box2.overlapArea(doorBox), 0.01f)
    }
}
