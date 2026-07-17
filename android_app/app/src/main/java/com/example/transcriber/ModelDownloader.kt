package com.example.transcriber

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

/**
 * HTTP-скачивание моделей с VPS (https://qaztribber.aidi-lab.kz/models/).
 *
 * Возможности:
 *  — Резюме (докачка) через Range: bytes=N- заголовок. Если .part-файл существует,
 *    скачивание продолжается с последнего байта.
 *  — Прогресс через [onProgress] (0..1f), скорость (байт/с), оставшееся время.
 *  — Отмена через coroutine cancellation — соединение закрывается, .part сохраняется.
 *  — Проверка целостности по Content-Length после завершения.
 */
class ModelDownloader(private val context: Context) {

    sealed class DownloadResult {
        data class Success(val file: File) : DownloadResult()
        data class Error(val message: String, val partialBytes: Long) : DownloadResult()
        object Cancelled : DownloadResult()
    }

    /**
     * Скачивает модель [modelName] с VPS в filesDir/models/.
     * Если .part-файл уже есть — докачивает с места обрыва.
     */
    suspend fun download(
        modelName: String,
        onProgress: (progress: Float, downloadedBytes: Long, totalBytes: Long, speedBps: Long, etaSec: Long) -> Unit
    ): DownloadResult = withContext(Dispatchers.IO) {
        val url = URL(ModelStorage.BASE_URL + modelName)
        val partFile = ModelStorage.partFile(context, modelName)
        val finalFile = ModelStorage.modelFile(context, modelName)
        partFile.parentFile?.mkdirs()

        var connection: HttpURLConnection? = null
        try {
            connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 60_000
                useCaches = false
                instanceFollowRedirects = true
                requestMethod = "GET"
            }

            // Resume: если .part есть, продолжаем с последнего байта.
            val existingBytes = if (partFile.exists()) partFile.length() else 0L
            if (existingBytes > 0) {
                connection.setRequestProperty("Range", "bytes=$existingBytes-")
                Log.i(TAG, "Resuming $modelName from byte $existingBytes")
            }

            val responseCode = connection.responseCode
            val isResume = responseCode == 206
            if (responseCode != 200 && responseCode != 206) {
                return@withContext DownloadResult.Error(
                    "Сервер вернул HTTP $responseCode", existingBytes
                )
            }

            val totalBytes = connection.contentLengthLong.let { cl ->
                if (isResume && cl > 0) existingBytes + cl
                else if (cl > 0) cl
                else -1L
            }

            val raf = RandomAccessFile(partFile, "rw")
            try {
                if (isResume) {
                    raf.seek(existingBytes)
                } else {
                    raf.setLength(0)
                }

                val buffer = ByteArray(64 * 1024)
                var downloaded = if (isResume) existingBytes else 0L
                var startTime = System.currentTimeMillis()
                var startBytes = downloaded

                connection.inputStream.use { input ->
                    while (true) {
                        // Проверка отмены
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        raf.write(buffer, 0, read)
                        downloaded += read

                        val now = System.currentTimeMillis()
                        val elapsedMs = now - startTime
                        if (elapsedMs > 500) { // обновляем прогресс каждые 500мс
                            val bytesInWindow = downloaded - startBytes
                            val speedBps = if (elapsedMs > 0) bytesInWindow * 1000 / elapsedMs else 0L
                            val remaining = if (totalBytes > 0) totalBytes - downloaded else 0L
                            val etaSec = if (speedBps > 0) remaining / speedBps else 0L
                            val progress = if (totalBytes > 0) downloaded.toFloat() / totalBytes else 0f
                            onProgress(progress, downloaded, totalBytes, speedBps, etaSec)
                            startTime = now
                            startBytes = downloaded
                        }
                    }
                }
                onProgress(
                    if (totalBytes > 0) 1f else 0f,
                    downloaded, totalBytes, 0L, 0L
                )
            } finally {
                raf.close()
            }

            // Проверка целостности
            if (totalBytes > 0 && partFile.length() != totalBytes) {
                return@withContext DownloadResult.Error(
                    "Размер не совпадает: ${partFile.length()} / $totalBytes",
                    partFile.length()
                )
            }

            // Переименование .part → финальный файл
            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                return@withContext DownloadResult.Error(
                    "Не удалось завершить сохранение", partFile.length()
                )
            }

            Log.i(TAG, "Downloaded $modelName: ${finalFile.length()} bytes")
            DownloadResult.Success(finalFile)
        } catch (e: kotlinx.coroutines.CancellationException) {
            Log.i(TAG, "Download cancelled: $modelName")
            DownloadResult.Cancelled
        } catch (e: Exception) {
            Log.e(TAG, "Download error: $modelName", e)
            val partial = if (partFile.exists()) partFile.length() else 0L
            DownloadResult.Error(e.message ?: "Ошибка сети", partial)
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        private const val TAG = "ModelDownloader"
    }
}
