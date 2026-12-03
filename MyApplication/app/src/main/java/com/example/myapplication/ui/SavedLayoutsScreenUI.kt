package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.model.ALL_PRESETS
import com.example.myapplication.model.AppDatabase
import com.example.myapplication.model.FurnitureConfig
import com.example.myapplication.model.FurnitureEntity
import com.example.myapplication.model.LayoutPlacementHelper
import com.example.myapplication.model.MeasurementUnit
import com.example.myapplication.model.RoomEntity
import com.example.myapplication.model.WallSide
import com.example.myapplication.ui.theme.BorderLight
import com.example.myapplication.ui.theme.CardGrayBg
import com.example.myapplication.ui.theme.PurpleLightBg
import com.example.myapplication.ui.theme.PurplePrimary
import com.example.myapplication.ui.theme.TextDark
import com.example.myapplication.ui.theme.TextMuted
import com.example.myapplication.util.ShareUtils
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedLayoutsScreenUI(
    selectedRoomId: Int = 1,
    onSelectRoomId: (Int) -> Unit = {},
    unit: MeasurementUnit = MeasurementUnit.CM,
    onNavigateToAR: (FurnitureConfig) -> Unit
) {
    val context = LocalContext.current
    val activeConfig = LocalConfiguration.current
    val view = LocalView.current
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

    LaunchedEffect(roomList, activeRoom.id) {
        if (roomList.isNotEmpty() && selectedRoomId != activeRoom.id) {
            onSelectRoomId(activeRoom.id)
        }
    }

    val placedFurnitureList by db.furnitureDao()
        .getFurnitureByRoom(activeRoom.id)
        .collectAsState(initial = emptyList())

    var showRoomEditor by remember { mutableStateOf(false) }
    var editingRoom by remember { mutableStateOf<RoomEntity?>(null) }
    var showQuickAddExisting by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.saved_eyebrow),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = PurplePrimary
                )
                Text(
                    text = stringResource(R.string.saved_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PurpleLightBg
                ) {
                    Text(
                        text = stringResource(R.string.saved_count_badge, placedFurnitureList.size),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = PurplePrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                IconButton(onClick = {
                    if (placedFurnitureList.isNotEmpty()) {
                        ShareUtils.captureSurfaceOrView(view) { bitmap ->
                            ShareUtils.shareBitmap(context, bitmap)
                        }
                    } else {
                        Toast.makeText(
                            context,
                            context.getString(R.string.saved_toast_no_share),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = stringResource(R.string.saved_desc_share),
                        tint = PurplePrimary
                    )
                }

                if (placedFurnitureList.isNotEmpty()) {
                    IconButton(onClick = {
                        coroutineScope.launch {
                            db.furnitureDao().deleteByRoom(activeRoom.id)
                            Toast.makeText(
                                context,
                                context.getString(R.string.saved_toast_cleared),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.saved_desc_delete_all),
                            tint = TextMuted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.saved_subtitle),
            fontSize = 12.5.sp,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 다중 방 선택 + 추가 + 커스터마이징 칩 바
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            roomList.forEach { room ->
                val isSelected = room.id == activeRoom.id
                Surface(
                    onClick = { onSelectRoomId(room.id) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) PurplePrimary else CardGrayBg,
                    border = BorderStroke(1.dp, if (isSelected) PurplePrimary else BorderLight)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${room.name} (${String.format(Locale.US, "%.1f", room.areaM2)}㎡)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else TextDark
                        )
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.room_edit_desc),
                                tint = Color.White,
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable {
                                        editingRoom = room
                                        showRoomEditor = true
                                    }
                            )
                        }
                    }
                }
            }

            Surface(
                onClick = {
                    editingRoom = null
                    showRoomEditor = true
                },
                shape = RoundedCornerShape(20.dp),
                color = PurpleLightBg,
                border = BorderStroke(1.dp, PurplePrimary.copy(alpha = 0.4f))
            ) {
                Text(
                    text = stringResource(R.string.room_add_chip),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = PurplePrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }

        if (placedFurnitureList.isNotEmpty()) {
            FurnitureReportCard(
                furnitureList = placedFurnitureList,
                room = activeRoom
            )
        } else {
            Spacer(modifier = Modifier.height(10.dp))
        }

        // 범례 (신규 vs 기존) + 빠른 기존 가구 추가 버튼
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardGrayBg, shape = RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(PurplePrimary)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.saved_legend_new),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextDark
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF4A4A4A))
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.saved_legend_existing),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextDark
                    )
                }
            }
            Surface(
                onClick = { showQuickAddExisting = true },
                shape = RoundedCornerShape(8.dp),
                color = Color.White,
                border = BorderStroke(1.dp, PurplePrimary.copy(alpha = 0.5f))
            ) {
                Text(
                    text = stringResource(R.string.saved_quick_add_existing),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = PurplePrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2D 방 커스터마이징 평면도 (방 가로/세로 비율 + 커스텀 문/창문 + 스마트 배치)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F2F5)),
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp),
            border = BorderStroke(2.dp, BorderLight)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                val density = LocalDensity.current
                val (roomBoxW, roomBoxH) = LayoutPlacementHelper.roomCanvasSizeDp(
                    room = activeRoom,
                    maxWidthDp = maxWidth.value,
                    maxHeightDp = maxHeight.value
                )
                val (refW, refH) = LayoutPlacementHelper.roomCanvasSizeDp(activeRoom)
                val scaleX = roomBoxW / refW
                val scaleY = roomBoxH / refH

                Box(
                    modifier = Modifier
                        .size(width = roomBoxW.dp, height = roomBoxH.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(3.dp, Color(0xFF2C3E50), RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .clipToBounds()
                ) {
                    // 방 치수 워터마크
                    Text(
                        text = "${MeasurementUnit.formatWithUnit(activeRoom.widthCm, unit)} × ${MeasurementUnit.formatWithUnit(activeRoom.depthCm, unit)}",
                        fontSize = 9.5.sp,
                        color = TextMuted.copy(alpha = 0.7f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    )

                    // 출입문 & 동선 안전 영역 렌더링
                    RenderDoorMarker(
                        room = activeRoom,
                        canvasW = roomBoxW,
                        canvasH = roomBoxH,
                        doorLabel = stringResource(R.string.saved_door_label)
                    )

                    // 창문 렌더링
                    RenderWindowMarker(
                        room = activeRoom,
                        canvasW = roomBoxW,
                        canvasH = roomBoxH
                    )

                    if (placedFurnitureList.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.saved_empty_plan),
                                fontSize = 12.5.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        placedFurnitureList.forEach { furniture ->
                            DraggableFurnitureBlock(
                                furniture = furniture,
                                room = activeRoom,
                                unit = unit,
                                containerWidthDp = roomBoxW,
                                containerHeightDp = roomBoxH,
                                scaleX = scaleX,
                                scaleY = scaleY,
                                densityScale = density.density,
                                onDragFinished = { newRefX, newRefY ->
                                    coroutineScope.launch {
                                        db.furnitureDao().updatePosition(furniture.id, newRefX, newRefY)
                                    }
                                },
                                onTap = {
                                    val wStr = MeasurementUnit.formatWithUnit(furniture.effectiveWidthCm, unit)
                                    val dStr = MeasurementUnit.formatWithUnit(furniture.effectiveDepthCm, unit)
                                    Toast.makeText(
                                        context,
                                        "${furniture.name} ($wStr × $dStr)",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.saved_drag_hint),
            fontSize = 11.sp,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(R.string.saved_list_title),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (placedFurnitureList.isEmpty()) {
            Text(
                text = stringResource(R.string.saved_list_empty),
                fontSize = 13.sp,
                color = TextMuted
            )
        } else {
            placedFurnitureList.forEach { furniture ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (furniture.isNew) PurpleLightBg else CardGrayBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (furniture.isNew) PurplePrimary else Color(0xFF4A4A4A))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = furniture.name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            onClick = {
                                                coroutineScope.launch {
                                                    db.furnitureDao().updateFurniture(
                                                        furniture.copy(isNew = !furniture.isNew)
                                                    )
                                                }
                                            },
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (furniture.isNew) PurplePrimary else Color(0xFF4A4A4A)
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    if (furniture.isNew) R.string.saved_badge_new else R.string.saved_badge_existing
                                                ),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(
                                            R.string.saved_item_dims,
                                            MeasurementUnit.formatWithUnit(furniture.effectiveWidthCm, unit),
                                            MeasurementUnit.formatWithUnit(furniture.effectiveDepthCm, unit),
                                            MeasurementUnit.formatWithUnit(furniture.heightCm, unit)
                                        ),
                                        fontSize = 11.5.sp,
                                        color = TextMuted
                                    )
                                }
                            }

                            IconButton(onClick = {
                                coroutineScope.launch {
                                    db.furnitureDao().deleteFurniture(furniture)
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.saved_desc_delete),
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val nextRotation = (furniture.rotationDeg + 90) % 180
                                    val (clampedX, clampedY) = LayoutPlacementHelper.clampOffset(
                                        xDp = furniture.xOffsetDp,
                                        yDp = furniture.yOffsetDp,
                                        widthCm = furniture.widthCm,
                                        depthCm = furniture.depthCm,
                                        room = activeRoom,
                                        rotationDeg = nextRotation
                                    )
                                    coroutineScope.launch {
                                        db.furnitureDao().updateFurniture(
                                            furniture.copy(
                                                rotationDeg = nextRotation,
                                                xOffsetDp = clampedX,
                                                yOffsetDp = clampedY
                                            )
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = TextDark,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.saved_btn_rotate),
                                    fontSize = 11.sp,
                                    color = TextDark
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    val config = FurnitureConfig(
                                        name = furniture.name,
                                        widthCm = furniture.widthCm,
                                        depthCm = furniture.depthCm,
                                        heightCm = furniture.heightCm,
                                        isNew = furniture.isNew
                                    )
                                    onNavigateToAR(config)
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.saved_btn_reverify),
                                    fontSize = 11.sp,
                                    color = PurplePrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }

    // 방 추가/커스터마이징 바텀시트
    if (showRoomEditor) {
        ModalBottomSheet(
            onDismissRequest = { showRoomEditor = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White
        ) {
            CompositionLocalProvider(
                LocalContext provides context,
                LocalConfiguration provides activeConfig
            ) {
                RoomEditorBottomSheetContent(
                    initialRoom = editingRoom,
                    unit = unit,
                    canDelete = roomList.size > 1,
                    onSave = { roomToSave ->
                        coroutineScope.launch {
                            if (editingRoom == null) {
                                val newId = db.roomDao().insertRoom(roomToSave).toInt()
                                onSelectRoomId(newId)
                            } else {
                                db.roomDao().updateRoom(roomToSave)
                            }
                            showRoomEditor = false
                        }
                    },
                    onDelete = { roomToDelete ->
                        if (roomList.size <= 1) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.room_toast_min_one),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            coroutineScope.launch {
                                db.furnitureDao().deleteByRoom(roomToDelete.id)
                                db.roomDao().deleteRoom(roomToDelete)
                                val fallback = roomList.firstOrNull { it.id != roomToDelete.id }
                                if (fallback != null) {
                                    onSelectRoomId(fallback.id)
                                }
                                showRoomEditor = false
                            }
                        }
                    },
                    onClose = { showRoomEditor = false }
                )
            }
        }
    }

    // 기존 가구 빠르게 추가 바텀시트
    if (showQuickAddExisting) {
        ModalBottomSheet(
            onDismissRequest = { showQuickAddExisting = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White
        ) {
            CompositionLocalProvider(
                LocalContext provides context,
                LocalConfiguration provides activeConfig
            ) {
                QuickAddExistingFurnitureSheet(
                    room = activeRoom,
                    unit = unit,
                    onAdd = { name, wCm, dCm, hCm ->
                        coroutineScope.launch {
                            val existing = db.furnitureDao().getFurnitureByRoomOnce(activeRoom.id)
                            val (smartX, smartY) = LayoutPlacementHelper.findSmartPlacementOffset(
                                room = activeRoom,
                                existing = existing,
                                widthCm = wCm,
                                depthCm = dCm
                            )
                            db.furnitureDao().insertFurniture(
                                FurnitureEntity(
                                    name = name,
                                    widthCm = wCm,
                                    depthCm = dCm,
                                    heightCm = hCm,
                                    xOffsetDp = smartX,
                                    yOffsetDp = smartY,
                                    isNew = false,
                                    roomId = activeRoom.id
                                )
                            )
                            showQuickAddExisting = false
                        }
                    },
                    onClose = { showQuickAddExisting = false }
                )
            }
        }
    }
}

@Composable
private fun QuickAddExistingFurnitureSheet(
    room: RoomEntity,
    unit: MeasurementUnit,
    onAdd: (String, Float, Float, Float) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var widthText by remember { mutableStateOf(MeasurementUnit.formatValue(110f, unit)) }
    var depthText by remember { mutableStateOf(MeasurementUnit.formatValue(200f, unit)) }
    var heightText by remember { mutableStateOf(MeasurementUnit.formatValue(45f, unit)) }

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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.saved_quick_add_title),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    text = stringResource(R.string.saved_quick_add_sub, room.name),
                    fontSize = 12.sp,
                    color = TextMuted
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.lang_sheet_close),
                    tint = TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ALL_PRESETS.forEach { preset ->
                val presetName = stringResource(preset.nameResId)
                Surface(
                    onClick = {
                        name = presetName
                        widthText = MeasurementUnit.formatValue(preset.w, unit)
                        depthText = MeasurementUnit.formatValue(preset.d, unit)
                        heightText = MeasurementUnit.formatValue(preset.h, unit)
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = PurpleLightBg
                ) {
                    Text(
                        text = presetName,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PurplePrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.home_label_name)) },
            placeholder = { Text(stringResource(R.string.home_hint_name)) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PurplePrimary,
                unfocusedBorderColor = BorderLight
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple(stringResource(R.string.home_label_width), widthText) { v: String -> widthText = v },
                Triple(stringResource(R.string.home_label_depth), depthText) { v: String -> depthText = v },
                Triple(stringResource(R.string.home_label_height), heightText) { v: String -> heightText = v }
            ).forEach { (label, value, setter) ->
                OutlinedTextField(
                    value = value,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) setter(filtered)
                    },
                    label = { Text(label, fontSize = 11.sp) },
                    suffix = { Text(unit.label, fontSize = 11.sp, color = TextMuted) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PurplePrimary,
                        unfocusedBorderColor = BorderLight
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = {
                val trimmed = name.trim()
                if (trimmed.isEmpty()) {
                    Toast.makeText(context, context.getString(R.string.toast_name_required), Toast.LENGTH_SHORT).show()
                    return@Button
                }
                val wCm = widthText.toFloatOrNull()?.let { MeasurementUnit.displayToCm(it, unit) } ?: 0f
                val dCm = depthText.toFloatOrNull()?.let { MeasurementUnit.displayToCm(it, unit) } ?: 0f
                val hCm = heightText.toFloatOrNull()?.let { MeasurementUnit.displayToCm(it, unit) } ?: 0f
                val cfg = FurnitureConfig(trimmed, wCm, dCm, hCm, isNew = false)
                if (!cfg.isValid()) {
                    Toast.makeText(context, context.getString(R.string.toast_invalid_dimensions), Toast.LENGTH_SHORT).show()
                    return@Button
                }
                onAdd(trimmed, wCm, dCm, hCm)
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = stringResource(R.string.saved_btn_add_place),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun RenderDoorMarker(
    room: RoomEntity,
    canvasW: Float,
    canvasH: Float,
    doorLabel: String
) {
    val clearance = LayoutPlacementHelper.doorClearanceRect(room, canvasW, canvasH) ?: return
    val wall = WallSide.fromKey(room.doorWall)

    // 출입문 앞 통행 안전 영역 음영
    Box(
        modifier = Modifier
            .offset(x = clearance.left.dp, y = clearance.top.dp)
            .size(
                width = (clearance.right - clearance.left).dp,
                height = (clearance.bottom - clearance.top).dp
            )
            .background(Color(0x1AE74C3C))
    )

    val (barW, barH, barX, barY) = when (wall) {
        WallSide.BOTTOM -> listOf(
            clearance.right - clearance.left,
            6f,
            clearance.left,
            canvasH - 6f
        )
        WallSide.TOP -> listOf(
            clearance.right - clearance.left,
            6f,
            clearance.left,
            0f
        )
        WallSide.LEFT -> listOf(
            6f,
            clearance.bottom - clearance.top,
            0f,
            clearance.top
        )
        WallSide.RIGHT -> listOf(
            6f,
            clearance.bottom - clearance.top,
            canvasW - 6f,
            clearance.top
        )
        WallSide.NONE -> return
    }

    Box(
        modifier = Modifier
            .offset(x = barX.dp, y = barY.dp)
            .size(width = barW.dp, height = barH.dp)
            .background(Color(0xFFE74C3C))
    )
    Text(
        text = doorLabel,
        fontSize = 9.sp,
        color = Color(0xFFE74C3C),
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .offset(
                x = (clearance.left + 6f).coerceIn(6f, canvasW - 28f).dp,
                y = (clearance.top + 6f).coerceIn(6f, canvasH - 18f).dp
            )
    )
}

@Composable
private fun RenderWindowMarker(
    room: RoomEntity,
    canvasW: Float,
    canvasH: Float
) {
    val wall = WallSide.fromKey(room.windowWall)
    if (wall == WallSide.NONE) return
    val ratio = room.windowOffsetRatio.coerceIn(0.15f, 0.85f)
    val spanW = (canvasW * 0.28f).coerceIn(48f, 96f)
    val spanH = (canvasH * 0.28f).coerceIn(48f, 96f)

    val (w, h, x, y) = when (wall) {
        WallSide.TOP -> listOf(spanW, 6f, (canvasW * ratio - spanW / 2f).coerceIn(8f, canvasW - spanW - 8f), 0f)
        WallSide.BOTTOM -> listOf(spanW, 6f, (canvasW * ratio - spanW / 2f).coerceIn(8f, canvasW - spanW - 8f), canvasH - 6f)
        WallSide.LEFT -> listOf(6f, spanH, 0f, (canvasH * ratio - spanH / 2f).coerceIn(8f, canvasH - spanH - 8f))
        WallSide.RIGHT -> listOf(6f, spanH, canvasW - 6f, (canvasH * ratio - spanH / 2f).coerceIn(8f, canvasH - spanH - 8f))
        WallSide.NONE -> return
    }

    Box(
        modifier = Modifier
            .offset(x = x.dp, y = y.dp)
            .size(width = w.dp, height = h.dp)
            .background(Color(0xFF3498DB))
    )
}

@Composable
private fun DraggableFurnitureBlock(
    furniture: FurnitureEntity,
    room: RoomEntity,
    unit: MeasurementUnit,
    containerWidthDp: Float,
    containerHeightDp: Float,
    scaleX: Float,
    scaleY: Float,
    densityScale: Float,
    onDragFinished: (Float, Float) -> Unit,
    onTap: () -> Unit
) {
    val (blockW, blockH) = LayoutPlacementHelper.blockSizeDp(
        widthCm = furniture.widthCm,
        depthCm = furniture.depthCm,
        room = room,
        canvasWidthDp = containerWidthDp,
        canvasHeightDp = containerHeightDp,
        rotationDeg = furniture.rotationDeg
    )
    val maxX = (containerWidthDp - blockW - 6f).coerceAtLeast(6f)
    val maxY = (containerHeightDp - blockH - 6f).coerceAtLeast(6f)

    var offsetX by remember(furniture.id, furniture.xOffsetDp, furniture.rotationDeg, containerWidthDp) {
        mutableFloatStateOf((furniture.xOffsetDp * scaleX).coerceIn(6f, maxX))
    }
    var offsetY by remember(furniture.id, furniture.yOffsetDp, furniture.rotationDeg, containerHeightDp) {
        mutableFloatStateOf((furniture.yOffsetDp * scaleY).coerceIn(6f, maxY))
    }

    val itemBgColor = if (furniture.isNew) PurplePrimary else Color(0xFF4A4A4A)
    val itemBorderColor = if (furniture.isNew) PurpleLightBg else Color.Transparent

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (offsetX * densityScale).roundToInt(),
                    (offsetY * densityScale).roundToInt()
                )
            }
            .size(width = blockW.dp, height = blockH.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(itemBgColor)
            .border(1.5.dp, itemBorderColor, RoundedCornerShape(6.dp))
            .pointerInput(furniture.id, maxX, maxY, scaleX, scaleY) {
                detectDragGestures(
                    onDragEnd = {
                        onDragFinished(
                            (offsetX / scaleX.coerceAtLeast(0.1f)),
                            (offsetY / scaleY.coerceAtLeast(0.1f))
                        )
                    },
                    onDragCancel = {
                        onDragFinished(
                            (offsetX / scaleX.coerceAtLeast(0.1f)),
                            (offsetY / scaleY.coerceAtLeast(0.1f))
                        )
                    }
                ) { change, dragAmount ->
                    change.consume()
                    offsetX = (offsetX + dragAmount.x / densityScale).coerceIn(6f, maxX)
                    offsetY = (offsetY + dragAmount.y / densityScale).coerceIn(6f, maxY)
                }
            }
            .clickable(onClick = onTap)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = furniture.name,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (blockH >= 38f) {
                Text(
                    text = "${MeasurementUnit.formatValue(furniture.effectiveWidthCm, unit)}×${MeasurementUnit.formatValue(furniture.effectiveDepthCm, unit)}",
                    fontSize = 8.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }
        }
    }
}
