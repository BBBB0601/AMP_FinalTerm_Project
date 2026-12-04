package com.example.myapplication.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.model.ALL_PRESETS
import com.example.myapplication.model.AppDatabase
import com.example.myapplication.model.FurnitureConfig
import com.example.myapplication.model.FurnitureEntity
import com.example.myapplication.model.FurniturePreset
import com.example.myapplication.model.LayoutPlacementHelper
import com.example.myapplication.model.MeasurementUnit
import com.example.myapplication.model.PRESETS
import com.example.myapplication.model.RoomEntity
import com.example.myapplication.network.HuggingFaceTrellisClient
import com.example.myapplication.network.ImageTo3DService
import com.example.myapplication.ui.theme.BorderLight
import com.example.myapplication.ui.theme.CardGrayBg
import com.example.myapplication.ui.theme.PurpleLightBg
import com.example.myapplication.ui.theme.PurplePrimary
import com.example.myapplication.ui.theme.TextDark
import com.example.myapplication.ui.theme.TextMuted
import com.example.myapplication.util.DimensionsParser
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

data class HomeFormState(
    val name: String = "",
    val widthText: String = "",
    val depthText: String = "",
    val heightText: String = "",
    val isNew: Boolean = true,
    val lastUnit: MeasurementUnit = MeasurementUnit.CM
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreenUI(
    formState: HomeFormState = HomeFormState(),
    onFormStateChange: (HomeFormState) -> Unit = {},
    selectedRoomId: Int = 1,
    onSelectRoomId: (Int) -> Unit = {},
    unit: MeasurementUnit = MeasurementUnit.CM,
    onNavigateToAR: (FurnitureConfig) -> Unit
) {
    val context = LocalContext.current
    val activeConfig = LocalConfiguration.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val db = remember { AppDatabase.getDatabase(context.applicationContext) }

    val defaultRoomName = stringResource(R.string.room_default_name)
    LaunchedEffect(Unit) {
        val defaultRoom = db.ensureDefaultRoom(defaultRoomName)
        if (selectedRoomId <= 0) {
            onSelectRoomId(defaultRoom.id)
        }
    }
    val roomList by db.roomDao().getAllRooms().collectAsState(initial = emptyList())
    val activeRoom = roomList.firstOrNull { it.id == selectedRoomId }
        ?: roomList.firstOrNull()
        ?: RoomEntity(id = 1, name = defaultRoomName)

    var showPresetsBottomSheet by remember { mutableStateOf(false) }
    var roomDropdownExpanded by remember { mutableStateOf(false) }

    // 설정에서 단위(cm <-> inch)가 변경되면 현재 입력된 수치도 자동 환산
    LaunchedEffect(unit) {
        if (formState.lastUnit != unit) {
            val wCm = formState.widthText.toFloatOrNull()?.let {
                MeasurementUnit.displayToCm(it, formState.lastUnit)
            }
            val dCm = formState.depthText.toFloatOrNull()?.let {
                MeasurementUnit.displayToCm(it, formState.lastUnit)
            }
            val hCm = formState.heightText.toFloatOrNull()?.let {
                MeasurementUnit.displayToCm(it, formState.lastUnit)
            }
            onFormStateChange(
                formState.copy(
                    widthText = wCm?.let { MeasurementUnit.formatValue(it, unit) } ?: formState.widthText,
                    depthText = dCm?.let { MeasurementUnit.formatValue(it, unit) } ?: formState.depthText,
                    heightText = hCm?.let { MeasurementUnit.formatValue(it, unit) } ?: formState.heightText,
                    lastUnit = unit
                )
            )
        }
    }

    val applyPreset: (FurniturePreset) -> Unit = { preset ->
        val localizedPresetName = context.getString(preset.nameResId)
        onFormStateChange(
            formState.copy(
                name = localizedPresetName,
                widthText = MeasurementUnit.formatValue(preset.w, unit),
                depthText = MeasurementUnit.formatValue(preset.d, unit),
                heightText = MeasurementUnit.formatValue(preset.h, unit),
                lastUnit = unit
            )
        )
    }

    // [SFR-008] 사진 -> 3D(.glb) 변환 상태 및 서비스
    val imageTo3DService: ImageTo3DService = remember { HuggingFaceTrellisClient() }
    var flowState by remember { mutableStateOf<ImageTo3DFlowState>(ImageTo3DFlowState.Idle) }
    var activeGenerationJob by remember { mutableStateOf<Job?>(null) }
    var pendingTargetConfig by remember { mutableStateOf<FurnitureConfig?>(null) }

    fun validateAndBuildConfig(): FurnitureConfig? {
        val trimmedName = formState.name.trim()
        if (trimmedName.isEmpty()) {
            Toast.makeText(
                context,
                context.getString(R.string.toast_name_required),
                Toast.LENGTH_SHORT
            ).show()
            return null
        }

        val rawW = formState.widthText.toFloatOrNull() ?: 0f
        val rawD = formState.depthText.toFloatOrNull() ?: 0f
        val rawH = formState.heightText.toFloatOrNull() ?: 0f

        val wCm = MeasurementUnit.displayToCm(rawW, unit)
        val dCm = MeasurementUnit.displayToCm(rawD, unit)
        val hCm = MeasurementUnit.displayToCm(rawH, unit)

        val config = FurnitureConfig(
            name = trimmedName,
            widthCm = wCm,
            depthCm = dCm,
            heightCm = hCm,
            isNew = formState.isNew
        )

        return if (config.isValid()) {
            config
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.toast_invalid_dimensions),
                Toast.LENGTH_SHORT
            ).show()
            null
        }
    }

    fun startImageTo3DGeneration(uri: Uri, targetConfig: FurnitureConfig) {
        activeGenerationJob?.cancel()
        flowState = ImageTo3DFlowState.Generating(
            selectedImageUri = uri,
            targetConfig = targetConfig,
            progressMessage = "서버에 사진을 업로드할 준비를 하고 있어요..."
        )
        activeGenerationJob = coroutineScope.launch {
            val result = imageTo3DService.generateGlbFromImage(
                context = context,
                imageUri = uri,
                onProgress = { msg ->
                    flowState = ImageTo3DFlowState.Generating(
                        selectedImageUri = uri,
                        targetConfig = targetConfig,
                        progressMessage = msg
                    )
                }
            )
            flowState = result.fold(
                onSuccess = { generated ->
                    ImageTo3DFlowState.PreviewConfirm(
                        selectedImageUri = uri,
                        targetConfig = targetConfig,
                        result = generated
                    )
                },
                onFailure = { error ->
                    ImageTo3DFlowState.Failed(
                        selectedImageUri = uri,
                        targetConfig = targetConfig,
                        errorMessage = error.message ?: "알 수 없는 네트워크 오류가 발생했습니다."
                    )
                }
            )
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val config = pendingTargetConfig
        if (uri != null && config != null) {
            startImageTo3DGeneration(uri, config)
        }
    }

    fun launchWithSave(config: FurnitureConfig) {
        coroutineScope.launch {
            val ensuredRoom = db.ensureDefaultRoom(defaultRoomName)
            val targetRoom = roomList.firstOrNull { it.id == activeRoom.id } ?: ensuredRoom
            val existing = db.furnitureDao().getFurnitureByRoomOnce(targetRoom.id)
            val (nextX, nextY) = LayoutPlacementHelper.findSmartPlacementOffset(
                room = targetRoom,
                existing = existing,
                widthCm = config.widthCm,
                depthCm = config.depthCm
            )
            db.furnitureDao().insertFurniture(
                FurnitureEntity(
                    name = config.name,
                    widthCm = config.widthCm,
                    depthCm = config.depthCm,
                    heightCm = config.heightCm,
                    xOffsetDp = nextX,
                    yOffsetDp = nextY,
                    isNew = config.isNew,
                    roomId = targetRoom.id
                )
            )
        }
        onNavigateToAR(config)
    }

    ImageTo3DFlowDialog(
        state = flowState,
        onDismiss = {
            activeGenerationJob?.cancel()
            activeGenerationJob = null
            flowState = ImageTo3DFlowState.Idle
        },
        onRetry = { uri, targetConfig -> startImageTo3DGeneration(uri, targetConfig) },
        onRepickPhoto = { targetConfig ->
            activeGenerationJob?.cancel()
            activeGenerationJob = null
            pendingTargetConfig = targetConfig
            flowState = ImageTo3DFlowState.Idle
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onFallbackToBox = { fallbackConfig ->
            flowState = ImageTo3DFlowState.Idle
            launchWithSave(fallbackConfig)
        },
        onConfirmAndLaunchAR = { confirmedConfig ->
            flowState = ImageTo3DFlowState.Idle
            launchWithSave(confirmedConfig)
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // 상단 로고 & 초기화 헤더 (SCR-001)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(PurplePrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Cube,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }
            IconButton(onClick = {
                roomDropdownExpanded = false
                pendingTargetConfig = null
                onFormStateChange(HomeFormState(lastUnit = unit))
                onSelectRoomId(roomList.firstOrNull()?.id ?: 1)
            }) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.home_reset_desc),
                    tint = TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 히어로 타이틀 (SCR-001)
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.home_headline_prefix),
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Text(
                text = stringResource(R.string.home_headline_highlight),
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = PurplePrimary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.home_subtitle),
            fontSize = 12.5.sp,
            color = TextMuted,
            lineHeight = 17.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        // STEP 1 카드 (SCR-001 #1, #2)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardGrayBg),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.home_step_1),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = PurplePrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Clock,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = stringResource(R.string.home_est_time),
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.home_card_title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 배치할 방 선택 스크롤 박스
                val selectableRooms = if (roomList.isNotEmpty()) roomList else listOf(activeRoom)
                val formatRoomLabel: (RoomEntity) -> String = { room ->
                    "${room.name} (${MeasurementUnit.formatValue(room.widthCm, unit)}×${MeasurementUnit.formatValue(room.depthCm, unit)}${unit.label})"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_label_room),
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                    ExposedDropdownMenuBox(
                        expanded = roomDropdownExpanded,
                        onExpandedChange = { roomDropdownExpanded = !roomDropdownExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (roomDropdownExpanded) PurplePrimary else BorderLight
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatRoomLabel(activeRoom),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                ExposedDropdownMenuDefaults.TrailingIcon(
                                    expanded = roomDropdownExpanded
                                )
                            }
                        }
                        ExposedDropdownMenu(
                            expanded = roomDropdownExpanded,
                            onDismissRequest = { roomDropdownExpanded = false },
                            modifier = Modifier
                                .background(Color.White)
                                .heightIn(max = 220.dp)
                        ) {
                            selectableRooms.forEach { room ->
                                val isSelected = room.id == activeRoom.id
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = formatRoomLabel(room),
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) PurplePrimary else TextDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    onClick = {
                                        onSelectRoomId(room.id)
                                        roomDropdownExpanded = false
                                    },
                                    modifier = Modifier.background(
                                        if (isSelected) PurpleLightBg.copy(alpha = 0.55f) else Color.White
                                    )
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                // 가구 이름 + 신규/기존 구분 칩
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.home_label_name),
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FurnitureTypeChip(
                            label = stringResource(R.string.home_type_new),
                            selected = formState.isNew,
                            onClick = { onFormStateChange(formState.copy(isNew = true)) }
                        )
                        FurnitureTypeChip(
                            label = stringResource(R.string.home_type_existing),
                            selected = !formState.isNew,
                            onClick = { onFormStateChange(formState.copy(isNew = false)) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = formState.name,
                    onValueChange = { onFormStateChange(formState.copy(name = it)) },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.home_hint_name),
                            fontSize = 13.sp,
                            color = TextMuted
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = PurplePrimary,
                        unfocusedBorderColor = BorderLight
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // W x D x H 숫자 입력
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DimensionInputField(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.home_label_width),
                        value = formState.widthText,
                        unitLabel = unit.label,
                        onValueChange = { onFormStateChange(formState.copy(widthText = it)) }
                    )
                    DimensionInputField(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.home_label_depth),
                        value = formState.depthText,
                        unitLabel = unit.label,
                        onValueChange = { onFormStateChange(formState.copy(depthText = it)) }
                    )
                    DimensionInputField(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.home_label_height),
                        value = formState.heightText,
                        unitLabel = unit.label,
                        onValueChange = { onFormStateChange(formState.copy(heightText = it)) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 거래 글에서 치수 가져오기 (SCR-001 #2)
                Surface(
                    onClick = {
                        val clipData = clipboardManager.getText()?.text
                        if (!clipData.isNullOrBlank()) {
                            val parsed = DimensionsParser.parseText(clipData)
                            if (parsed != null) {
                                onFormStateChange(
                                    formState.copy(
                                        widthText = MeasurementUnit.formatValue(parsed.width, unit),
                                        depthText = MeasurementUnit.formatValue(parsed.depth, unit),
                                        heightText = MeasurementUnit.formatValue(parsed.height, unit),
                                        lastUnit = unit
                                    )
                                )
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.toast_parse_success),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.toast_parse_fail),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else {
                            Toast.makeText(
                                context,
                                context.getString(R.string.toast_clipboard_empty),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PurpleLightBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Clipboard,
                                contentDescription = null,
                                tint = PurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.home_import_clipboard_title),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Text(
                                text = stringResource(R.string.home_import_clipboard_sub),
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 자주 찾는 가구 헤더 + 전체 보기 바텀시트 트리거 (SCR-001 #3 + SFR-001)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.home_presets_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showPresetsBottomSheet = true }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_presets_more),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PurplePrimary
                )
                Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = null,
                    tint = PurplePrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        // 3개 핵심 프리셋 카드 (SCR-001 #3 피그마 스타일)
        val currentWCm = formState.widthText.toFloatOrNull()?.let { MeasurementUnit.displayToCm(it, unit) }
        val currentDCm = formState.depthText.toFloatOrNull()?.let { MeasurementUnit.displayToCm(it, unit) }
        val currentHCm = formState.heightText.toFloatOrNull()?.let { MeasurementUnit.displayToCm(it, unit) }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            PRESETS.forEach { preset ->
                val presetName = stringResource(preset.nameResId)
                val iconVector = presetIcon(preset)
                val isSelected = (
                    formState.name == presetName || formState.name == preset.fallbackName
                    ) && currentWCm != null && currentDCm != null && currentHCm != null &&
                    abs(currentWCm - preset.w) < 0.5f &&
                    abs(currentDCm - preset.d) < 0.5f &&
                    abs(currentHCm - preset.h) < 0.5f

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { applyPreset(preset) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) Color.White else CardGrayBg
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) PurplePrimary else BorderLight
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 11.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (iconVector != null) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) PurpleLightBg else Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = null,
                                    tint = PurplePrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Text(
                            text = presetName,
                            fontSize = if (iconVector != null) 12.sp else 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${MeasurementUnit.formatValue(preset.w, unit)} × ${MeasurementUnit.formatValue(preset.d, unit)} × ${MeasurementUnit.formatValue(preset.h, unit)}",
                            fontSize = 10.sp,
                            color = TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // AR로 공간 확인하기 CTA 버튼 (SCR-001 #4)
        Button(
            onClick = {
                val config = validateAndBuildConfig() ?: return@Button
                launchWithSave(config)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.Camera,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.home_cta_ar),
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = {
                val config = validateAndBuildConfig() ?: return@OutlinedButton
                pendingTargetConfig = config
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = PurpleLightBg,
                contentColor = PurplePrimary
            ),
            border = BorderStroke(1.5.dp, PurplePrimary)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.Cube,
                    contentDescription = null,
                    tint = PurplePrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "사진으로 3D 모델 생성 후 AR 확인하기 (AI)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.home_privacy_note),
                fontSize = 11.sp,
                color = TextMuted
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
    }

    // [SFR-001] 추가 가구 프리셋 바텀시트
    if (showPresetsBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPresetsBottomSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White
        ) {
            CompositionLocalProvider(
                LocalContext provides context,
                LocalConfiguration provides activeConfig
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.home_presets_sheet_title),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Text(
                                text = stringResource(R.string.home_presets_sheet_sub),
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                        IconButton(onClick = { showPresetsBottomSheet = false }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.lang_sheet_close),
                                tint = TextMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    ALL_PRESETS.forEach { preset ->
                        val presetName = stringResource(preset.nameResId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    applyPreset(preset)
                                    showPresetsBottomSheet = false
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val sheetIcon = presetIcon(preset)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (sheetIcon != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(PurpleLightBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = sheetIcon,
                                            contentDescription = null,
                                            tint = PurplePrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                }
                                Text(
                                    text = presetName,
                                    fontSize = if (sheetIcon != null) 14.sp else 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextDark
                                )
                            }
                            Text(
                                text = "${MeasurementUnit.formatValue(preset.w, unit)} × ${MeasurementUnit.formatValue(preset.d, unit)} × ${MeasurementUnit.formatValue(preset.h, unit)} ${unit.label}",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DimensionInputField(
    modifier: Modifier,
    label: String,
    value: String,
    unitLabel: String,
    onValueChange: (String) -> Unit
) {
    Column(modifier = modifier) {
        Text(text = label, fontSize = 12.sp, color = TextMuted)
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() || it == '.' }
                if (filtered.count { it == '.' } <= 1) {
                    onValueChange(filtered)
                }
            },
            suffix = { Text(text = unitLabel, fontSize = 11.5.sp, color = TextMuted) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = PurplePrimary,
                unfocusedBorderColor = BorderLight
            ),
            singleLine = true
        )
    }
}

@Composable
private fun FurnitureTypeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) PurpleLightBg else Color.White,
        border = BorderStroke(1.dp, if (selected) PurplePrimary else BorderLight)
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) PurplePrimary else TextMuted,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private fun presetIcon(preset: FurniturePreset): ImageVector? = when (preset.nameResId) {
    R.string.preset_desk -> AppIcons.Desk
    R.string.preset_drawer -> AppIcons.Drawer
    R.string.preset_fridge -> AppIcons.Fridge
    R.string.preset_bed -> AppIcons.Bed
    R.string.preset_wardrobe -> AppIcons.Wardrobe
    R.string.preset_table -> AppIcons.DiningTable
    else -> null
}
