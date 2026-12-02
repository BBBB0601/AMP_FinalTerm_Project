package com.example.myapplication.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.myapplication.R
import java.io.File
import java.io.FileOutputStream

object ShareUtils {

    /**
     * 일반 View를 Bitmap으로 캡처합니다. (크기가 0 이하인 경우 1x1 안전 반환)
     */
    fun captureView(view: View): Bitmap {
        val width = view.width.coerceAtLeast(1)
        val height = view.height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        view.draw(canvas)
        return bitmap
    }

    /**
     * UaaL 통합 시 Unity SurfaceView가 존재하면 PixelCopy로 화면 버퍼를 캡처하고,
     * 없으면 일반 View 캡처로 폴백합니다.
     */
    fun captureSurfaceOrView(view: View, onCaptured: (Bitmap) -> Unit) {
        val surfaceView = findSurfaceView(view)
        if (surfaceView != null && surfaceView.width > 0 && surfaceView.height > 0 && surfaceView.holder.surface.isValid) {
            val bitmap = Bitmap.createBitmap(surfaceView.width, surfaceView.height, Bitmap.Config.ARGB_8888)
            PixelCopy.request(
                surfaceView,
                bitmap,
                { result ->
                    if (result == PixelCopy.SUCCESS) {
                        onCaptured(bitmap)
                    } else {
                        onCaptured(captureView(view))
                    }
                },
                Handler(Looper.getMainLooper())
            )
        } else {
            onCaptured(captureView(view))
        }
    }

    private fun findSurfaceView(root: View): SurfaceView? {
        if (root is SurfaceView) return root
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                findSurfaceView(root.getChildAt(i))?.let { return it }
            }
        }
        return null
    }

    /**
     * 캡처된 비트맵을 Android MediaStore(Pictures/RoomFitAR)에 저장합니다.
     */
    fun saveBitmapToGallery(context: Context, bitmap: Bitmap): Uri? {
        val filename = "RoomFit_${System.currentTimeMillis()}.png"
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/RoomFitAR")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues) ?: return null
        return try {
            resolver.openOutputStream(imageUri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(imageUri, contentValues, null, null)
            }
            imageUri
        } catch (e: Exception) {
            resolver.delete(imageUri, null, null)
            null
        }
    }

    /**
     * 비트맵을 MediaStore에 저장하고 FileProvider를 통해 시스템 공유 다이얼로그를 호출합니다.
     */
    fun shareBitmap(
        context: Context,
        bitmap: Bitmap,
        title: String = context.getString(R.string.saved_share_subject),
        saveToGallery: Boolean = true
    ) {
        try {
            if (saveToGallery) {
                val savedUri = saveBitmapToGallery(context, bitmap)
                if (savedUri != null) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.saved_toast_saved_gallery),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            val cachePath = File(context.cacheDir, "images")
            cachePath.mkdirs()
            val file = File(cachePath, "roomfit_layout.png")
            FileOutputStream(file).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }

            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, context.getString(R.string.saved_share_text))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(
                Intent.createChooser(shareIntent, context.getString(R.string.saved_share_chooser))
            )
        } catch (e: Exception) {
            Toast.makeText(
                context,
                context.getString(R.string.saved_toast_share_fail),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
