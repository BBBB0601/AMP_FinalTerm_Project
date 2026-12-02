package com.example.myapplication.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.myapplication.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class ImageTo3DResult(
    val glbFile: File,
    val previewImageFile: File?,
    val sourceLabel: String
)

interface ImageTo3DService {
    suspend fun generateGlbFromImage(
        context: Context,
        imageUri: Uri,
        onProgress: (String) -> Unit
    ): Result<ImageTo3DResult>
}

/**
 * [SFR-008] 무료 HuggingFace Space(Microsoft TRELLIS) Gradio Queue API 기반 단일 이미지 -> 3D(.glb) 클라이언트.
 * - 동일 session_hash로 start_session -> preprocess_image -> generate_and_extract_glb 순차 호출
 * - local.properties의 HF_API_TOKEN(BuildConfig.HF_API_TOKEN)을 Bearer 헤더로 전송해 ZeroGPU 무료 할당량 확보
 * - 추후 로컬 GPU 서버(LocalServerImageTo3DClient) 또는 상용 API로 1줄 교체 가능
 */
class HuggingFaceTrellisClient(
    private val spaceBaseUrl: String = DEFAULT_SPACE_URL,
    private val hfToken: String = BuildConfig.HF_API_TOKEN
) : ImageTo3DService {

    companion object {
        const val DEFAULT_SPACE_URL = "https://trellis-community-trellis.hf.space"
        private const val MAX_IMAGE_EDGE_PX = 1024
        private const val DEFAULT_FN_START_SESSION = 4
        private const val DEFAULT_FN_PREPROCESS = 8
        private const val DEFAULT_FN_GENERATE_GLB = 11
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(240, TimeUnit.SECONDS)
        .callTimeout(300, TimeUnit.SECONDS)
        .build()

    override suspend fun generateGlbFromImage(
        context: Context,
        imageUri: Uri,
        onProgress: (String) -> Unit
    ): Result<ImageTo3DResult> = withContext(Dispatchers.IO) {
        var tempUploadFile: File? = null
        var tempVideoFile: File? = null
        try {
            val sessionHash = UUID.randomUUID().toString().replace("-", "").take(12)

            onProgress("1/4 사진을 최적화하고 AI 서버에 업로드하고 있어요...")
            tempUploadFile = prepareUploadImage(context, imageUri)
            val uploadedServerPath = uploadFileToGradio(tempUploadFile)
            val uploadedFileData = buildGradioFileData(uploadedServerPath, tempUploadFile.name)

            // 동적 fn_index 조회 (실패 시 검증된 기본 인덱스 사용)
            val fnIndices = resolveFunctionIndices()
            val fnStartSession = fnIndices["start_session"] ?: DEFAULT_FN_START_SESSION
            val fnPreprocess = fnIndices["preprocess_image"] ?: DEFAULT_FN_PREPROCESS
            val fnGenerateGlb = fnIndices["generate_and_extract_glb"] ?: DEFAULT_FN_GENERATE_GLB

            // 1) 세션 임시 디렉토리 생성 (start_session)
            callGradioQueue(
                fnIndex = fnStartSession,
                payloadData = JSONArray(),
                sessionHash = sessionHash
            )

            // 2) 배경 제거 전처리 (preprocess_image)
            onProgress("2/4 가구 배경을 정리하고 있어요...")
            val preprocessedFileData = try {
                val preData = callGradioQueue(
                    fnIndex = fnPreprocess,
                    payloadData = JSONArray().put(uploadedFileData),
                    sessionHash = sessionHash
                )
                preData.optJSONObject(0) ?: uploadedFileData
            } catch (_: Throwable) {
                uploadedFileData
            }

            // 3) 3D 모델 생성 및 GLB 추출 (generate_and_extract_glb)
            onProgress("3/4 AI가 3D 가구 모델을 생성하고 있어요...\n(보통 30초~1분 정도 걸립니다)")
            val genPayload = JSONArray().apply {
                put(preprocessedFileData) // image
                put(JSONArray())          // multiimages
                put(false)                // is_multiimage (Gradio State)
                put(0)                    // seed
                put(7.5)                  // ss_guidance_strength
                put(16)                   // ss_sampling_steps (얇은 구조 디테일 보강)
                put(3.0)                  // slat_guidance_strength
                put(16)                   // slat_sampling_steps
                put("stochastic")         // multiimage_algo
                put(0.90)                 // mesh_simplify (다리/틈새 뭉개짐 완화)
                put(1024)                 // texture_size (1K)
            }

            val genResultArray = callGradioQueue(
                fnIndex = fnGenerateGlb,
                payloadData = genPayload,
                sessionHash = sessionHash,
                onQueueStatus = { statusText ->
                    onProgress("3/4 AI가 3D 가구 모델을 생성하고 있어요...\n$statusText")
                }
            )

            val glbUrl = findUrlByExtension(genResultArray, ".glb")
                ?: throw IOException("생성된 3D 모델(.glb) 다운로드 주소를 찾지 못했습니다.")

            onProgress("4/4 3D 모델과 미리보기를 기기에 저장하고 있어요...")
            val modelDir = File(context.filesDir, "generated_models").apply { mkdirs() }
            val timestamp = System.currentTimeMillis()
            val glbFile = File(modelDir, "furniture_$timestamp.glb")
            downloadToFile(glbUrl, glbFile)

            if (!glbFile.exists() || glbFile.length() == 0L) {
                throw IOException("다운로드된 .glb 파일이 비어 있습니다.")
            }

            // 프리뷰 이미지 확보: 1순위 결과 3D 렌더링 비디오 첫 프레임 -> 2순위 배경 제거된 누끼 이미지
            val previewFile = File(modelDir, "preview_$timestamp.png")
            var hasPreview = false

            val videoUrl = findUrlByExtension(genResultArray, ".mp4")
            if (!videoUrl.isNullOrBlank()) {
                try {
                    tempVideoFile = File(context.cacheDir, "trellis_preview_$timestamp.mp4")
                    downloadToFile(videoUrl, tempVideoFile)
                    hasPreview = extractFirstFrameFromVideo(tempVideoFile, previewFile)
                } catch (_: Throwable) {
                    hasPreview = false
                }
            }

            if (!hasPreview) {
                val preprocessedUrl = resolveGradioUrl(preprocessedFileData)
                if (!preprocessedUrl.isNullOrBlank()) {
                    try {
                        downloadToFile(preprocessedUrl, previewFile)
                        hasPreview = previewFile.exists() && previewFile.length() > 0L
                    } catch (_: Throwable) {
                        hasPreview = false
                    }
                }
            }

            Result.success(
                ImageTo3DResult(
                    glbFile = glbFile,
                    previewImageFile = if (hasPreview) previewFile else null,
                    sourceLabel = "HuggingFace TRELLIS"
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            tempUploadFile?.delete()
            tempVideoFile?.delete()
        }
    }

    private fun Request.Builder.applyAuthHeader(): Request.Builder {
        if (hfToken.isNotBlank()) {
            header("Authorization", "Bearer $hfToken")
        }
        return this
    }

    private fun resolveFunctionIndices(): Map<String, Int> {
        return try {
            val req = Request.Builder()
                .url("$spaceBaseUrl/config")
                .applyAuthHeader()
                .get()
                .build()
            client.newCall(req).execute().use { response ->
                if (!response.isSuccessful) return emptyMap()
                val body = response.body?.string().orEmpty()
                val root = JSONObject(body)
                val deps = root.optJSONArray("dependencies") ?: return emptyMap()
                val map = mutableMapOf<String, Int>()
                for (i in 0 until deps.length()) {
                    val dep = deps.optJSONObject(i) ?: continue
                    val apiName = dep.optString("api_name")
                    if (apiName.isNotBlank()) {
                        map[apiName] = i
                    }
                }
                map
            }
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    private fun prepareUploadImage(context: Context, imageUri: Uri): File {
        val rawBytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
            ?: throw IOException("선택한 이미지를 읽을 수 없습니다.")

        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: throw IOException("지원하지 않는 이미지 형식입니다.")

        val resized = scaleDownBitmap(decoded, MAX_IMAGE_EDGE_PX)
        val outFile = File(context.cacheDir, "upload_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { fos ->
            resized.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }
        if (resized !== decoded) {
            resized.recycle()
        }
        decoded.recycle()
        return outFile
    }

    private fun scaleDownBitmap(src: Bitmap, maxEdge: Int): Bitmap {
        val w = src.width
        val h = src.height
        val longest = maxOf(w, h)
        if (longest <= maxEdge) return src
        val ratio = maxEdge.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            src,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun uploadFileToGradio(file: File): String {
        val multipartBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "files",
                file.name,
                file.asRequestBody("image/jpeg".toMediaType())
            )
            .build()

        val request = Request.Builder()
            .url("$spaceBaseUrl/gradio_api/upload")
            .applyAuthHeader()
            .post(multipartBody)
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("이미지 업로드 실패 (HTTP ${response.code}): $body")
            }
            val arr = JSONArray(body)
            if (arr.length() == 0) {
                throw IOException("서버가 업로드 경로를 반환하지 않았습니다.")
            }
            val first = arr.get(0)
            return when (first) {
                is String -> first
                is JSONObject -> first.optString("path").ifBlank {
                    throw IOException("업로드 응답에서 path를 찾지 못했습니다.")
                }
                else -> throw IOException("예상치 못한 업로드 응답 형식입니다.")
            }
        }
    }

    private fun buildGradioFileData(serverPath: String, origName: String): JSONObject {
        return JSONObject().apply {
            put("path", serverPath)
            put("orig_name", origName)
            put("meta", JSONObject().put("_type", "gradio.FileData"))
        }
    }

    private fun callGradioQueue(
        fnIndex: Int,
        payloadData: JSONArray,
        sessionHash: String,
        onQueueStatus: ((String) -> Unit)? = null
    ): JSONArray {
        val joinBody = JSONObject().apply {
            put("data", payloadData)
            put("fn_index", fnIndex)
            put("session_hash", sessionHash)
        }.toString()

        val joinReq = Request.Builder()
            .url("$spaceBaseUrl/gradio_api/queue/join")
            .applyAuthHeader()
            .post(joinBody.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val eventId = client.newCall(joinReq).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("AI 작업 등록 실패 (HTTP ${response.code}): $body")
            }
            JSONObject(body).optString("event_id").ifBlank {
                throw IOException("event_id를 받지 못했습니다: $body")
            }
        }

        val sseReq = Request.Builder()
            .url("$spaceBaseUrl/gradio_api/queue/data?session_hash=$sessionHash")
            .applyAuthHeader()
            .get()
            .build()

        client.newCall(sseReq).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("AI 생성 결과 스트림 연결 실패 (HTTP ${response.code})")
            }
            val reader = response.body?.charStream()?.buffered()
                ?: throw IOException("서버 스트림이 비어 있습니다.")

            var line: String?
            while (reader.readLine().also { line = it } != null) {
                val trimmed = line!!.trim()
                if (!trimmed.startsWith("data:")) continue

                val jsonText = trimmed.removePrefix("data:").trim()
                if (jsonText.isBlank()) continue

                val msgObj = try {
                    JSONObject(jsonText)
                } catch (_: Throwable) {
                    continue
                }

                when (msgObj.optString("msg")) {
                    "estimation" -> {
                        val rank = msgObj.optInt("rank", -1)
                        val etaSec = msgObj.optDouble("rank_eta", -1.0)
                        if (rank >= 0) {
                            val etaText = if (etaSec > 0) " (예상 약 ${etaSec.roundToInt()}초)" else ""
                            onQueueStatus?.invoke("대기열 순번 ${rank + 1}번$etaText")
                        }
                    }
                    "process_starts" -> {
                        onQueueStatus?.invoke("GPU에서 3D 메시 생성을 시작했어요...")
                    }
                    "queue_full" -> {
                        throw IOException("무료 AI 서버 대기열이 가득 찼습니다. 잠시 후 다시 시도해 주세요.")
                    }
                    "unexpected_error" -> {
                        val err = msgObj.optString("message").ifBlank { "알 수 없는 서버 오류" }
                        throw IOException(err)
                    }
                    "process_completed" -> {
                        if (msgObj.optString("event_id") != eventId) continue
                        val success = msgObj.optBoolean("success", false)
                        val outputObj = msgObj.optJSONObject("output")
                        if (!success) {
                            val rawErr = outputObj?.optString("error").orEmpty()
                            val title = msgObj?.optString("title").orEmpty()
                            val friendly = when {
                                rawErr.contains("quota", ignoreCase = true) ||
                                    title.contains("quota", ignoreCase = true) -> {
                                    if (hfToken.isBlank()) {
                                        "HuggingFace 무료 GPU 할당량이 부족합니다.\nlocal.properties에 HF_API_TOKEN을 설정한 뒤 다시 빌드해 주세요."
                                    } else {
                                        "오늘의 HuggingFace 무료 GPU 할당량을 모두 사용했습니다. ($rawErr)"
                                    }
                                }
                                rawErr.isNotBlank() -> "AI 생성 오류: $rawErr"
                                else -> "AI 서버에서 모델 생성에 실패했습니다."
                            }
                            throw IOException(friendly)
                        }
                        return outputObj?.optJSONArray("data") ?: JSONArray()
                    }
                }
            }
            throw IOException("3D 생성 완료 응답을 받기 전에 연결이 종료되었습니다.")
        }
    }

    private fun findUrlByExtension(node: Any?, extension: String): String? {
        when (node) {
            is String -> {
                if (node.contains(extension, ignoreCase = true)) {
                    return resolveGradioUrl(node)
                }
            }
            is JSONObject -> {
                val directUrl = resolveGradioUrl(node)
                if (!directUrl.isNullOrBlank() && directUrl.contains(extension, ignoreCase = true)) {
                    return directUrl
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val found = findUrlByExtension(node.opt(keys.next()), extension)
                    if (!found.isNullOrBlank()) return found
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    val found = findUrlByExtension(node.opt(i), extension)
                    if (!found.isNullOrBlank()) return found
                }
            }
        }
        return null
    }

    private fun resolveGradioUrl(item: Any?): String? {
        return when (item) {
            is String -> {
                when {
                    item.startsWith("http://") || item.startsWith("https://") -> item
                    item.isNotBlank() -> "$spaceBaseUrl/gradio_api/file=$item"
                    else -> null
                }
            }
            is JSONObject -> {
                val url = item.optString("url")
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    url
                } else {
                    val path = item.optString("path")
                    if (path.isNotBlank()) "$spaceBaseUrl/gradio_api/file=$path" else null
                }
            }
            else -> null
        }
    }

    private fun downloadToFile(url: String, destFile: File) {
        val request = Request.Builder()
            .url(url)
            .applyAuthHeader()
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("파일 다운로드 실패 (HTTP ${response.code}): $url")
            }
            val bodyStream = response.body?.byteStream()
                ?: throw IOException("다운로드 스트림이 비어 있습니다.")
            FileOutputStream(destFile).use { fos ->
                bodyStream.copyTo(fos)
                fos.flush()
            }
        }
    }

    private fun extractFirstFrameFromVideo(videoFile: File, outPng: File): Boolean {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(videoFile.absolutePath)
            val bitmap = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L)
            if (bitmap != null) {
                FileOutputStream(outPng).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
                }
                bitmap.recycle()
                true
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        } finally {
            try {
                retriever.release()
            } catch (_: Throwable) {
            }
        }
    }
}

/**
 * [대안 2] HuggingFace 무료 대기열이 길 때 로컬 PC FastAPI 서버(POST /api/generate)로 즉시 전환하기 위한 클라이언트.
 */
class LocalServerImageTo3DClient(
    private val serverBaseUrl: String
) : ImageTo3DService {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    override suspend fun generateGlbFromImage(
        context: Context,
        imageUri: Uri,
        onProgress: (String) -> Unit
    ): Result<ImageTo3DResult> = withContext(Dispatchers.IO) {
        var tempFile: File? = null
        try {
            onProgress("로컬 AI 서버로 사진을 전송하고 있어요...")
            val bytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                ?: throw IOException("이미지를 읽을 수 없습니다.")
            tempFile = File(context.cacheDir, "local_upload_${System.currentTimeMillis()}.jpg")
            tempFile.writeBytes(bytes)

            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("image", tempFile.name, tempFile.asRequestBody("image/jpeg".toMediaType()))
                .build()

            val request = Request.Builder()
                .url("${serverBaseUrl.trimEnd('/')}/api/generate")
                .post(body)
                .build()

            onProgress("로컬 GPU에서 3D 가구 모델을 생성하고 있어요...")
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("로컬 서버 응답 실패 (HTTP ${response.code})")
                }
                val modelDir = File(context.filesDir, "generated_models").apply { mkdirs() }
                val glbFile = File(modelDir, "local_furniture_${System.currentTimeMillis()}.glb")
                val stream = response.body?.byteStream() ?: throw IOException("빈 응답입니다.")
                FileOutputStream(glbFile).use { fos ->
                    stream.copyTo(fos)
                    fos.flush()
                }
                Result.success(
                    ImageTo3DResult(
                        glbFile = glbFile,
                        previewImageFile = null,
                        sourceLabel = "Local AI Server"
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            tempFile?.delete()
        }
    }
}
