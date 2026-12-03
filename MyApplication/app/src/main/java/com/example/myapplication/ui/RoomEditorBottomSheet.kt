package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.model.MeasurementUnit
import com.example.myapplication.model.ROOM_TEMPLATES
import com.example.myapplication.model.RoomEntity
import com.example.myapplication.model.WallSide
import com.example.myapplication.ui.theme.BorderLight
import com.example.myapplication.ui.theme.DangerRed
import com.example.myapplication.ui.theme.PurpleLightBg
import com.example.myapplication.ui.theme.PurplePrimary
import com.example.myapplication.ui.theme.TextDark
import com.example.myapplication.ui.theme.TextMuted

@Composable
fun RoomEditorBottomSheetContent(
    initialRoom: RoomEntity?,
    unit: MeasurementUnit,
    canDelete: Boolean,
    onSave: (RoomEntity) -> Unit,
    onDelete: (RoomEntity) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val isEditing = initialRoom != null

    var name by remember(initialRoom?.id) {
        mutableStateOf(initialRoom?.name ?: "")
    }
    var widthText by remember(initialRoom?.id, unit) {
        mutableStateOf(MeasurementUnit.formatValue(initialRoom?.widthCm ?: 350f, unit))
    }
    var depthText by remember(initialRoom?.id, unit) {
        mutableStateOf(MeasurementUnit.formatValue(initialRoom?.depthCm ?: 350f, unit))
    }
    var doorWall by remember(initialRoom?.id) {
        mutableStateOf(WallSide.fromKey(initialRoom?.doorWall))
    }
    var doorRatio by remember(initialRoom?.id) {
        mutableFloatStateOf(initialRoom?.doorOffsetRatio ?: 0.25f)
    }
    var windowWall by remember(initialRoom?.id) {
        mutableStateOf(WallSide.fromKey(initialRoom?.windowWall ?: WallSide.TOP.key))
    }
    var windowRatio by remember(initialRoom?.id) {
        mutableFloatStateOf(initialRoom?.windowOffsetRatio ?: 0.5f)
    }

    val wallOptions = listOf(
        WallSide.BOTTOM to stringResource(R.string.room_wall_bottom),
        WallSide.TOP to stringResource(R.string.room_wall_top),
        WallSide.LEFT to stringResource(R.string.room_wall_left),
        WallSide.RIGHT to stringResource(R.string.room_wall_right)
    )
    val windowOptions = wallOptions + (WallSide.NONE to stringResource(R.string.room_wall_none))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    if (isEditing) R.string.room_editor_edit_title else R.string.room_editor_add_title
                ),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.lang_sheet_close),
                    tint = TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.room_editor_name_label),
            fontSize = 12.sp,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = {
                Text(
                    text = stringResource(R.string.room_editor_name_hint),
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

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.room_editor_size_preset),
            fontSize = 12.sp,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ROOM_TEMPLATES.forEach { template ->
                Surface(
                    onClick = {
                        widthText = MeasurementUnit.formatValue(template.widthCm, unit)
                        depthText = MeasurementUnit.formatValue(template.depthCm, unit)
                        if (name.isBlank()) {
                            name = context.getString(template.labelResId).substringBefore(" (")
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = PurpleLightBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(template.labelResId),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PurplePrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.room_editor_width_label),
                    fontSize = 12.sp,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = widthText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) widthText = filtered
                    },
                    suffix = { Text(unit.label, fontSize = 11.sp, color = TextMuted) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PurplePrimary,
                        unfocusedBorderColor = BorderLight
                    )
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.room_editor_depth_label),
                    fontSize = 12.sp,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = depthText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) depthText = filtered
                    },
                    suffix = { Text(unit.label, fontSize = 11.sp, color = TextMuted) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PurplePrimary,
                        unfocusedBorderColor = BorderLight
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(R.string.room_editor_door_wall),
            fontSize = 12.sp,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            wallOptions.forEach { (side, label) ->
                WallOptionChip(
                    label = label,
                    selected = doorWall == side,
                    onClick = { doorWall = side },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.room_editor_door_pos),
            fontSize = 11.sp,
            color = TextMuted
        )
        Slider(
            value = doorRatio,
            onValueChange = { doorRatio = it },
            valueRange = 0.15f..0.85f,
            colors = SliderDefaults.colors(thumbColor = PurplePrimary, activeTrackColor = PurplePrimary)
        )

        Text(
            text = stringResource(R.string.room_editor_window_wall),
            fontSize = 12.sp,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            windowOptions.forEach { (side, label) ->
                WallOptionChip(
                    label = label,
                    selected = windowWall == side,
                    onClick = { windowWall = side },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (windowWall != WallSide.NONE) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.room_editor_window_pos),
                fontSize = 11.sp,
                color = TextMuted
            )
            Slider(
                value = windowRatio,
                onValueChange = { windowRatio = it },
                valueRange = 0.15f..0.85f,
                colors = SliderDefaults.colors(thumbColor = Color(0xFF3498DB), activeTrackColor = Color(0xFF3498DB))
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (canDelete && initialRoom != null) {
                OutlinedButton(
                    onClick = { onDelete(initialRoom) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, DangerRed),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.room_editor_delete),
                        color = DangerRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val wCm = widthText.toFloatOrNull()?.let { MeasurementUnit.displayToCm(it, unit) } ?: 0f
                    val dCm = depthText.toFloatOrNull()?.let { MeasurementUnit.displayToCm(it, unit) } ?: 0f
                    if (
                        trimmedName.isBlank() ||
                        wCm !in RoomEntity.MIN_ROOM_DIM_CM..RoomEntity.MAX_ROOM_DIM_CM ||
                        dCm !in RoomEntity.MIN_ROOM_DIM_CM..RoomEntity.MAX_ROOM_DIM_CM
                    ) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.room_toast_invalid),
                            Toast.LENGTH_SHORT
                        ).show()
                        return@Button
                    }

                    val updated = (initialRoom ?: RoomEntity(name = trimmedName)).copy(
                        name = trimmedName,
                        widthCm = wCm,
                        depthCm = dCm,
                        doorWall = doorWall.key,
                        doorOffsetRatio = doorRatio,
                        windowWall = windowWall.key,
                        windowOffsetRatio = windowRatio
                    )
                    onSave(updated)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text(
                    text = stringResource(R.string.room_editor_save),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun WallOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) PurpleLightBg else Color.White,
        border = BorderStroke(1.dp, if (selected) PurplePrimary else BorderLight),
        modifier = modifier
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) PurplePrimary else TextMuted,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
        )
    }
}
