package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.model.AppDatabase
import com.example.myapplication.model.FurnitureConfig
import com.example.myapplication.model.FurnitureEntity
import com.example.myapplication.model.LayoutPlacementHelper
import com.example.myapplication.model.MeasurementUnit
import com.example.myapplication.ui.theme.BorderLight
import com.example.myapplication.ui.theme.CardGrayBg
import com.example.myapplication.ui.theme.PurpleLightBg
import com.example.myapplication.ui.theme.PurplePrimary
import com.example.myapplication.ui.theme.TextDark
import com.example.myapplication.ui.theme.TextMuted
import com.example.myapplication.util.ShareUtils
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SavedLayoutsScreenUI(
    unit: MeasurementUnit = MeasurementUnit.CM,
    onNavigateToAR: (FurnitureConfig) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val db = remember { AppDatabase.getDatabase(context.applicationContext) }

    val placedFurnitureList by db.furnitureDao().getAllFurniture().collectAsState(initial = emptyList())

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
                    fontSize = 21.sp,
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
                            db.furnitureDao().deleteAll()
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

        Spacer(modifier = Modifier.height(8.dp))

        if (placedFurnitureList.isNotEmpty()) {
            FurnitureReportCard(furnitureList = placedFurnitureList)
        }

        // 범례 (신규 vs 기존)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardGrayBg, shape = RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(PurplePrimary)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.saved_legend_new),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextDark
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF4A4A4A))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.saved_legend_existing),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextDark
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2D 원룸 도면 캔버스
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F2F5)),
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
            border = BorderStroke(2.dp, BorderLight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .border(3.dp, Color(0xFF2C3E50), RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .clipToBounds()
                ) {
                    val density = LocalDensity.current
                    val containerWidthDp = maxWidth.value
                    val containerHeightDp = maxHeight.value

                    // 현관 (하단 좌측)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 20.dp)
                            .size(40.dp, 6.dp)
                            .background(Color(0xFFE74C3C))
                    )
                    Text(
                        text = stringResource(R.string.saved_door_label),
                        fontSize = 9.sp,
                        color = Color(0xFFE74C3C),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 26.dp, bottom = 8.dp)
                    )

                    // 창문 (상단 중앙)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .size(80.dp, 6.dp)
                            .background(Color(0xFF3498DB))
                    )

                    if (placedFurnitureList.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.saved_empty_plan),
                                fontSize = 13.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        placedFurnitureList.forEach { furniture ->
                            DraggableFurnitureBlock(
                                furniture = furniture,
                                unit = unit,
                                containerWidthDp = containerWidthDp,
                                containerHeightDp = containerHeightDp,
                                densityScale = density.density,
                                onDragFinished = { newX, newY ->
                                    coroutineScope.launch {
                                        db.furnitureDao().updatePosition(furniture.id, newX, newY)
                                    }
                                },
                                onTap = {
                                    val wStr = MeasurementUnit.formatWithUnit(furniture.widthCm, unit)
                                    val dStr = MeasurementUnit.formatWithUnit(furniture.depthCm, unit)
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

        if (placedFurnitureList.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.saved_drag_hint),
                fontSize = 11.sp,
                color = TextMuted
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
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
                                        MeasurementUnit.formatWithUnit(furniture.widthCm, unit),
                                        MeasurementUnit.formatWithUnit(furniture.depthCm, unit),
                                        MeasurementUnit.formatWithUnit(furniture.heightCm, unit)
                                    ),
                                    fontSize = 11.5.sp,
                                    color = TextMuted
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.saved_btn_reverify),
                                    fontSize = 11.sp,
                                    color = PurplePrimary
                                )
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
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun DraggableFurnitureBlock(
    furniture: FurnitureEntity,
    unit: MeasurementUnit,
    containerWidthDp: Float,
    containerHeightDp: Float,
    densityScale: Float,
    onDragFinished: (Float, Float) -> Unit,
    onTap: () -> Unit
) {
    val (blockW, blockH) = LayoutPlacementHelper.blockSizeDp(furniture.widthCm, furniture.depthCm)
    val maxX = (containerWidthDp - blockW - 6f).coerceAtLeast(6f)
    val maxY = (containerHeightDp - blockH - 22f).coerceAtLeast(10f)

    var offsetX by remember(furniture.id, furniture.xOffsetDp) {
        mutableFloatStateOf(furniture.xOffsetDp.coerceIn(6f, maxX))
    }
    var offsetY by remember(furniture.id, furniture.yOffsetDp) {
        mutableFloatStateOf(furniture.yOffsetDp.coerceIn(10f, maxY))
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
            .pointerInput(furniture.id, maxX, maxY) {
                detectDragGestures(
                    onDragEnd = { onDragFinished(offsetX, offsetY) },
                    onDragCancel = { onDragFinished(offsetX, offsetY) }
                ) { change, dragAmount ->
                    change.consume()
                    offsetX = (offsetX + dragAmount.x / densityScale).coerceIn(6f, maxX)
                    offsetY = (offsetY + dragAmount.y / densityScale).coerceIn(10f, maxY)
                }
            }
            .clickable(onClick = onTap)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = furniture.name,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (blockH >= 42f) {
                Text(
                    text = "${MeasurementUnit.formatValue(furniture.widthCm, unit)}×${MeasurementUnit.formatValue(furniture.depthCm, unit)}",
                    fontSize = 8.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }
        }
    }
}
