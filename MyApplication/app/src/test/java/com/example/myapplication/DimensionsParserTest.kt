package com.example.myapplication

import com.example.myapplication.util.DimensionsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DimensionsParserTest {

    @Test
    fun parseText_explicitKoreanWithSeparators_returnsDimensions() {
        val result = DimensionsParser.parseText("원목 책상 팝니다. 사이즈 가로 80 x 깊이 40 x 높이 120cm 상태 좋아요")
        assertNotNull(result)
        assertEquals(80f, result!!.width, 0.01f)
        assertEquals(40f, result.depth, 0.01f)
        assertEquals(120f, result.height, 0.01f)
    }

    @Test
    fun parseText_spaceSeparatedKoreanLabels_returnsDimensions() {
        val result = DimensionsParser.parseText("이케아 서랍장 가로 120cm 세로 60cm 높이 75cm")
        assertNotNull(result)
        assertEquals(120f, result!!.width, 0.01f)
        assertEquals(60f, result.depth, 0.01f)
        assertEquals(75f, result.height, 0.01f)
    }

    @Test
    fun parseText_outOfOrderLabels_mapsCorrectAxes() {
        val result = DimensionsParser.parseText("높이 85, 폭 47 깊이 50")
        assertNotNull(result)
        assertEquals(47f, result!!.width, 0.01f)
        assertEquals(50f, result.depth, 0.01f)
        assertEquals(85f, result.height, 0.01f)
    }

    @Test
    fun parseText_englishLabels_returnsDimensions() {
        val result = DimensionsParser.parseText("W: 140 D: 70 H: 74")
        assertNotNull(result)
        assertEquals(140f, result!!.width, 0.01f)
        assertEquals(70f, result.depth, 0.01f)
        assertEquals(74f, result.height, 0.01f)
    }

    @Test
    fun parseText_simpleTripleMultiply_returnsDimensions() {
        val result = DimensionsParser.parseText("미니 냉장고 47*50*85")
        assertNotNull(result)
        assertEquals(47f, result!!.width, 0.01f)
        assertEquals(50f, result.depth, 0.01f)
        assertEquals(85f, result.height, 0.01f)
    }

    @Test
    fun parseText_millimetersAndMeters_convertsToCm() {
        val mmResult = DimensionsParser.parseText("1200 x 600 x 750 mm")
        assertNotNull(mmResult)
        assertEquals(120f, mmResult!!.width, 0.01f)
        assertEquals(60f, mmResult.depth, 0.01f)
        assertEquals(75f, mmResult.height, 0.01f)

        val mResult = DimensionsParser.parseText("1.2m x 0.6m x 0.75m")
        assertNotNull(mResult)
        assertEquals(120f, mResult!!.width, 0.01f)
        assertEquals(60f, mResult.depth, 0.01f)
        assertEquals(75f, mResult.height, 0.01f)
    }

    @Test
    fun parseText_invalidOrEmptyText_returnsNull() {
        assertNull(DimensionsParser.parseText(""))
        assertNull(DimensionsParser.parseText("책상 급처합니다 직거래만"))
        assertNull(DimensionsParser.parseText("120 x 60"))
    }
}
