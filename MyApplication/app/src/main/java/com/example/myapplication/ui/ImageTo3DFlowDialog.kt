package com.example.myapplication.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.model.FurnitureConfig
import com.example.myapplication.network.ImageTo3DResult
import com.example.myapplication.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ImageTo3DFlowState {
    data object Idle : ImageTo3DFlowState
    data class Generating(
        val selectedImageUri: Uri,
        val targetConfig: FurnitureConfig,
        val progressMessage: String
    ) : ImageTo3DFlowState
    data class PreviewConfirm(
        val selectedImageUri: Uri,
        val targetConfig: FurnitureConfig,
        val result: ImageTo3DResult
    ) : ImageTo3DFlowState
    data class Failed(
        val selectedImageUri: Uri,
        val targetConfig: FurnitureConfig,
        val errorMessage: String
    ) : ImageTo3DFlowState
}

/**
 * [SFR-008] 확정된 사진 -> 3D 모델 생성 모달:
 * 1) 대기 상태: 업로드한 원본 사진 + 적용 예정 치수 요약 + 실시간 대기열/진행 안내
 * 2) 완료 상태: 생성된 3D 모델 프리뷰 + 미리 입력한 치수 요약 + "이 모델로 AR에 배치할까요?" 확인
 * 3) 실패 상태: 재시도 또는 기존 기본 3D 박스 모드로 폴백
 */
@Composable
fun ImageTo3DFlowDialog(
    state: ImageTo3DFlowState,
    onDismiss: () -> Unit,
    onRetry: (Uri, FurnitureConfig) -> Unit,
    onRepickPhoto: (FurnitureConfig) -> Unit,
    onFallbackToBox: (FurnitureConfig) -> Unit,
    onConfirmAndLaunchAR: (FurnitureConfig) -> Unit
) {
    if (state is ImageTo3DFlowState.Idle) return

    Dialog(
        onDismissRequest = {
            if (state !is ImageTo3DFlowState.Generating) {
                onDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = state !is ImageTo3DFlowState.Generating,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (state) {
                    is ImageTo3DFlowState.Generating -> {
                        GeneratingContent(
                            imageUri = state.selectedImageUri,
                            targetConfig = state.targetConfig,
                            progressMessage = state.progressMessage,
                            onCancel = onDismiss
                        )
                    }

                    is ImageTo3DFlowState.PreviewConfirm -> {
                        PreviewConfirmContent(
                            selectedImageUri = state.selectedImageUri,
                            targetConfig = state.targetConfig,
                            result = state.result,
                            onRepickPhoto = { onRepickPhoto(state.targetConfig) },
                            onConfirm = {
                                onConfirmAndLaunchAR(
                                    state.targetConfig.copy(
                                        modelPath = state.result.glbFile.absolutePath
                                    )
                                )
                            }
                        )
                    }

                    is ImageTo3DFlowState.Failed -> {
                        FailedContent(
                            imageUri = state.selectedImageUri,
                            errorMessage = state.errorMessage,
                            onRetry = { onRetry(state.selectedImageUri, state.targetConfig) },
                            onFallbackToBox = {
                                onFallbackToBox(state.targetConfig.copy(modelPath = null))
                            },
                            onDismiss = onDismiss
                        )
                    }

                    ImageTo3DFlowState.Idle -> Unit
                }
            }
        }
    }
}

@Composable
private fun DimensionSummaryBadge(config: FurnitureConfig) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = PurpleLightBg,
        border = BorderStroke(1.dp, PurplePrimary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = config.name.ifBlank { "가구" },
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Text(
                text = "${config.widthCm.toInt()} × ${config.depthCm.toInt()} × ${config.heightCm.toInt()} cm",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = PurplePrimary
            )
        }
    }
}

@Composable
private fun GeneratingContent(
    imageUri: Uri,
    targetConfig: FurnitureConfig,
    progressMessage: String,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val previewBitmap by produceState<Bitmap?>(initialValue = null, imageUri) {
        value = loadBitmapFromUri(context, imageUri)
    }

    Text(
        text = "3D 가구 모델 생성 중",
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = TextDark
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "모델이 반환될 때까지 잠시만 기다려 주세요.",
        fontSize = 13.sp,
        color = TextMuted,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(12.dp))
    DimensionSummaryBadge(targetConfig)

    Spacer(modifier = Modifier.height(14.dp))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CardGrayBg),
        contentAlignment = Alignment.Center
    ) {
        if (previewBitmap != null) {
            Image(
                bitmap = previewBitmap!!.asImageBitmap(),
                contentDescription = "업로드한 가구 사진",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
            )
        }
        CircularProgressIndicator(
            color = Color.White,
            strokeWidth = 3.5.dp,
            modifier = Modifier.size(44.dp)
        )
    }

    Spacer(modifier = Modifier.height(14.dp))

    Text(
        text = progressMessage,
        fontSize = 13.sp,
        color = PurplePrimary,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
        lineHeight = 19.sp
    )

    Spacer(modifier = Modifier.height(18.dp))

    OutlinedButton(
        onClick = onCancel,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Text("생성 취소", color = TextDark)
    }
}

@Composable
private fun PreviewConfirmContent(
    selectedImageUri: Uri,
    targetConfig: FurnitureConfig,
    result: ImageTo3DResult,
    onRepickPhoto: () -> Unit,
    onConfirm: () -> Unit
) {
    val context = LocalContext.current
    val previewBitmap by produceState<Bitmap?>(initialValue = null, result.previewImageFile, selectedImageUri) {
        value = loadBitmapFromFile(result.previewImageFile) ?: loadBitmapFromUri(context, selectedImageUri)
    }

    Text(
        text = "3D 모델 생성 완료",
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = TextDark
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = "미리 보시기를 원하시는 가구(모델)가 맞으신가요?",
        fontSize = 13.sp,
        color = TextMuted,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(14.dp))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CardGrayBg),
        contentAlignment = Alignment.Center
    ) {
        if (previewBitmap != null) {
            Image(
                bitmap = previewBitmap!!.asImageBitmap(),
                contentDescription = "생성된 3D 모델 프리뷰",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        } else {
            Text("3D 모델 준비 완료 (.glb)", fontSize = 13.sp, color = TextMuted)
        }
    }

    Spacer(modifier = Modifier.height(8.dp))
    val fileSizeKb = (result.glbFile.length() / 1024L).coerceAtLeast(1L)
    Text(
        text = "${result.sourceLabel} · ${fileSizeKb}KB GLB 준비됨",
        fontSize = 11.sp,
        color = TextMuted
    )

    Spacer(modifier = Modifier.height(14.dp))
    DimensionSummaryBadge(targetConfig)
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "위 실측 규격에 맞춰 1:1 비율로 AR 바닥에 배치됩니다.",
        fontSize = 11.sp,
        color = TextMuted,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(18.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onRepickPhoto,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderLight)
        ) {
            Text("다른 사진", color = TextDark, fontSize = 13.sp)
        }
        Button(
            onClick = onConfirm,
            modifier = Modifier
                .weight(1.6f)
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
        ) {
            Text("AR로 배치하기", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun FailedContent(
    imageUri: Uri,
    errorMessage: String,
    onRetry: () -> Unit,
    onFallbackToBox: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val previewBitmap by produceState<Bitmap?>(initialValue = null, imageUri) {
        value = loadBitmapFromUri(context, imageUri)
    }

    Text(
        text = "3D 모델 생성에 실패했어요",
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFFDC2626)
    )
    Spacer(modifier = Modifier.height(10.dp))

    if (previewBitmap != null) {
        Image(
            bitmap = previewBitmap!!.asImageBitmap(),
            contentDescription = "선택한 사진",
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(10.dp))
    }

    Text(
        text = errorMessage,
        fontSize = 12.sp,
        color = TextMuted,
        textAlign = TextAlign.Center,
        lineHeight = 18.sp
    )

    Spacer(modifier = Modifier.height(16.dp))

    Button(
        onClick = onRetry,
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
    ) {
        Text("다시 시도하기", fontWeight = FontWeight.Bold)
    }

    Spacer(modifier = Modifier.height(8.dp))

    OutlinedButton(
        onClick = onFallbackToBox,
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Text("기본 3D 박스로 AR 진행", color = TextDark)
    }

    Spacer(modifier = Modifier.height(6.dp))

    TextButton(onClick = onDismiss) {
        Text("닫기", color = TextMuted)
    }
}

private suspend fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    } catch (_: Throwable) {
        null
    }
}

private suspend fun loadBitmapFromFile(file: File?): Bitmap? = withContext(Dispatchers.IO) {
    if (file == null || !file.exists()) return@withContext null
    try {
        BitmapFactory.decodeFile(file.absolutePath)
    } catch (_: Throwable) {
        null
    }
}
