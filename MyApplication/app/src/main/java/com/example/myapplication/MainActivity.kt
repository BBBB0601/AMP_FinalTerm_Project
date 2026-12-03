package com.example.myapplication

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.myapplication.model.AppSettings
import com.example.myapplication.model.FurnitureConfig
import com.example.myapplication.model.MeasurementUnit
import com.example.myapplication.model.SettingsRepository
import com.example.myapplication.ui.AppIcons
import com.example.myapplication.ui.HomeFormState
import com.example.myapplication.ui.HomeScreenUI
import com.example.myapplication.ui.SavedLayoutsScreenUI
import com.example.myapplication.ui.SettingsScreenUI
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.ui.theme.PurpleLightBg
import com.example.myapplication.ui.theme.PurplePrimary
import com.example.myapplication.ui.theme.TextMuted

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val baseContext = LocalContext.current
                val settingsRepo = remember { SettingsRepository(baseContext) }
                var settings by remember { mutableStateOf(settingsRepo.load()) }
                val localizedContext = remember(settings.language) {
                    SettingsRepository.createLocalizedContext(baseContext, settings.language)
                }

                CompositionLocalProvider(LocalContext provides localizedContext) {
                    MainAppScreen(
                        settings = settings,
                        onSettingsChanged = { updated ->
                            settings = updated
                            settingsRepo.save(updated)
                        },
                        onNavigateToAR = { config ->
                            Log.d("ARBridgeMock", "UnitySendMessage(ARBridgeManager, OnReceiveFurnitureData): ${config.toUnityJson()}")
                            val dimsSummary = "${MeasurementUnit.formatWithUnit(config.widthCm, settings.unit)} × " +
                                "${MeasurementUnit.formatWithUnit(config.depthCm, settings.unit)} × " +
                                MeasurementUnit.formatWithUnit(config.heightCm, settings.unit)
                            Toast.makeText(
                                localizedContext,
                                localizedContext.getString(R.string.toast_ar_bridge_ready, config.name, dimsSummary),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun MainAppScreen(
    settings: AppSettings = AppSettings(),
    onSettingsChanged: (AppSettings) -> Unit = {},
    onNavigateToAR: (FurnitureConfig) -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0: 홈, 1: 저장한 배치, 2: 설정
    var selectedRoomId by rememberSaveable { mutableIntStateOf(1) }
    var homeFormState by remember { mutableStateOf(HomeFormState()) }

    Scaffold(
        containerColor = Color.White,
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Filled.Home else Icons.Outlined.Home,
                            contentDescription = stringResource(R.string.nav_home)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_home)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PurplePrimary,
                        selectedTextColor = PurplePrimary,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted,
                        indicatorColor = PurpleLightBg
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = AppIcons.Layers,
                            contentDescription = stringResource(R.string.nav_saved),
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_saved)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PurplePrimary,
                        selectedTextColor = PurplePrimary,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted,
                        indicatorColor = PurpleLightBg
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 2) Icons.Filled.Settings else Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.nav_settings)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_settings)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PurplePrimary,
                        selectedTextColor = PurplePrimary,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted,
                        indicatorColor = PurpleLightBg
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> HomeScreenUI(
                    formState = homeFormState,
                    onFormStateChange = { homeFormState = it },
                    selectedRoomId = selectedRoomId,
                    onSelectRoomId = { selectedRoomId = it },
                    unit = settings.unit,
                    onNavigateToAR = onNavigateToAR
                )
                1 -> SavedLayoutsScreenUI(
                    selectedRoomId = selectedRoomId,
                    onSelectRoomId = { selectedRoomId = it },
                    unit = settings.unit,
                    onNavigateToAR = onNavigateToAR
                )
                2 -> SettingsScreenUI(
                    settings = settings,
                    onSettingsChanged = onSettingsChanged,
                    onBack = { selectedTab = 0 }
                )
            }
        }
    }
}
