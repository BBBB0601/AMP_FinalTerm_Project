package com.example.myapplication

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapplication.model.AppLanguage
import com.example.myapplication.model.AppSettings
import com.example.myapplication.model.FurnitureConfig
import com.example.myapplication.model.MeasurementUnit
import com.example.myapplication.model.SettingsRepository
import com.example.myapplication.ui.HomeFormState
import com.example.myapplication.ui.HomeScreenUI
import com.example.myapplication.ui.theme.MyApplicationTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomFitUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun homeScreen_presetAndNavigationCallback_sendCorrectConfig() {
        var launchedConfig: FurnitureConfig? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                val baseContext = LocalContext.current
                val koContext = remember {
                    SettingsRepository.createLocalizedContext(baseContext, AppLanguage.KO)
                }
                var state by remember { mutableStateOf(HomeFormState()) }
                CompositionLocalProvider(LocalContext provides koContext) {
                    HomeScreenUI(
                        formState = state,
                        onFormStateChange = { state = it },
                        unit = MeasurementUnit.CM,
                        onNavigateToAR = { launchedConfig = it }
                    )
                }
            }
        }

        // 초기 진입 시 입력란이 비어 있고 방 선택 박스가 표시되는지 확인
        composeTestRule.onNodeWithText("예: 책상, 3단 서랍장").assertIsDisplayed()
        composeTestRule.onNodeWithText("배치할 방").assertIsDisplayed()

        // 방 선택 스크롤박스 열기 및 항목 선택 확인
        composeTestRule.onNodeWithText("내 원룸 (350×350cm)").performScrollTo().performClick()
        composeTestRule.onAllNodesWithText("내 원룸 (350×350cm)").onLast().performClick()

        // 프리셋 카드 클릭 시 3단 서랍장 치수(80x40x90) 반영 확인
        composeTestRule.onNodeWithText("3단 서랍장").performScrollTo().performClick()
        composeTestRule.onNodeWithText("80").assertIsDisplayed()
        composeTestRule.onNodeWithText("40").assertIsDisplayed()
        composeTestRule.onNodeWithText("90").assertIsDisplayed()

        // 상단 초기화(새로고침) 버튼 클릭 시 모든 입력 초기화 확인
        composeTestRule.onNodeWithContentDescription("초기화").performScrollTo().performClick()
        composeTestRule.onNodeWithText("예: 책상, 3단 서랍장").assertIsDisplayed()
        composeTestRule.onNodeWithText("80").assertDoesNotExist()

        // 다시 프리셋 선택 + 기존 배치 가구 칩 선택 후 AR 버튼 클릭
        composeTestRule.onNodeWithText("3단 서랍장").performScrollTo().performClick()
        composeTestRule.onNodeWithText("기존 배치 가구").performScrollTo().performClick()
        composeTestRule.onNodeWithText("AR로 공간 확인하기").performScrollTo().performClick()

        assertNotNull(launchedConfig)
        assertEquals("3단 서랍장", launchedConfig!!.name)
        assertEquals(0.80f, launchedConfig!!.widthM, 0.01f)
        assertEquals(0.40f, launchedConfig!!.depthM, 0.01f)
        assertEquals(0.90f, launchedConfig!!.heightM, 0.01f)
        assertEquals(false, launchedConfig!!.isNew)

        val json = JSONObject(launchedConfig!!.toUnityJson())
        assertEquals("3단 서랍장", json.getString("name"))
        assertEquals("meter", json.getString("unit"))
    }

    @Test
    fun mainAppScreen_settingsPersistAcrossTabs_andLanguageSwitchUpdatesUi() {
        composeTestRule.setContent {
            MyApplicationTheme {
                val baseContext = LocalContext.current
                var settings by remember { mutableStateOf(AppSettings()) }
                val localizedContext = remember(settings.language) {
                    SettingsRepository.createLocalizedContext(baseContext, settings.language)
                }
                CompositionLocalProvider(LocalContext provides localizedContext) {
                    MainAppScreen(
                        settings = settings,
                        onSettingsChanged = { settings = it },
                        onNavigateToAR = {}
                    )
                }
            }
        }

        // 홈 -> 프리셋 '소형 냉장고' 선택
        composeTestRule.onNodeWithText("소형 냉장고").performScrollTo().performClick()

        // 설정 탭 이동 -> 단위 inch 변경 & 언어 English 선택 (한국어/영어 2개 국어 MVP 확인)
        composeTestRule.onNodeWithText("설정").performClick()
        composeTestRule.onNodeWithText("inch").performClick()
        composeTestRule.onNodeWithText("언어").performClick()
        composeTestRule.onNodeWithText("언어를 선택하세요").assertIsDisplayed()
        composeTestRule.onNodeWithText("日本語").assertDoesNotExist()
        composeTestRule.onNodeWithText("简体中文").assertDoesNotExist()
        composeTestRule.onNodeWithText("English").performClick()

        // 영어로 즉시 반영 확인
        composeTestRule.onNodeWithText("Measurement Unit").assertIsDisplayed()

        // 홈 탭으로 이동 시 영어 UI + inch 단위 + 기존 선택한 가구명('소형 냉장고') 유지 확인
        composeTestRule.onNodeWithText("Home").performClick()
        composeTestRule.onNodeWithText("Check Space in AR").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("소형 냉장고").performScrollTo().assertIsDisplayed()

        // 설정 탭 재진입 시에도 English 유지 확인
        composeTestRule.onNodeWithText("Settings").performClick()
        composeTestRule.onNodeWithContentDescription("Back").assertIsDisplayed()
    }

    @Test
    fun mainAppScreen_addFurnitureAndOpenSavedLayouts_rendersReportAndList() {
        composeTestRule.setContent {
            MyApplicationTheme {
                val baseContext = LocalContext.current
                val settings by remember { mutableStateOf(AppSettings()) }
                val localizedContext = remember(settings.language) {
                    SettingsRepository.createLocalizedContext(baseContext, settings.language)
                }
                CompositionLocalProvider(LocalContext provides localizedContext) {
                    MainAppScreen(
                        settings = settings,
                        onSettingsChanged = {},
                        onNavigateToAR = {}
                    )
                }
            }
        }

        // 홈에서 소형 냉장고 선택 후 AR 확인(DB 저장)
        composeTestRule.onNodeWithText("소형 냉장고").performScrollTo().performClick()
        composeTestRule.onNodeWithText("AR로 공간 확인하기").performScrollTo().performClick()

        // 저장한 배치 탭으로 이동 후 리포트 카드 및 목록 렌더링 확인
        composeTestRule.onNodeWithText("저장한 배치").performClick()
        composeTestRule.onNodeWithText("우리 집 방 & 가구 도면").assertIsDisplayed()
        composeTestRule.onNodeWithText("+ 방 추가").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("배치된 가구 목록").performScrollTo().assertIsDisplayed()

        val existingAnbangCount = composeTestRule
            .onAllNodesWithText("안방 (15.2㎡)")
            .fetchSemanticsNodes()
            .size

        // 새 방 추가 바텀시트 열기 및 저장 검증
        composeTestRule.onNodeWithText("+ 방 추가").performScrollTo().performClick()
        composeTestRule.onNodeWithText("새 방 추가").assertIsDisplayed()
        composeTestRule.onNodeWithText("안방 (400×380)").performClick()
        composeTestRule.onNodeWithText("저장하기").performScrollTo().performClick()

        // 새로 만든 '안방' 방이 칩에 추가 표시되는지 확인
        val updatedAnbangChips = composeTestRule.onAllNodesWithText("안방 (15.2㎡)")
        assertEquals(existingAnbangCount + 1, updatedAnbangChips.fetchSemanticsNodes().size)
        updatedAnbangChips.onLast().performScrollTo().assertIsDisplayed()
    }
}
