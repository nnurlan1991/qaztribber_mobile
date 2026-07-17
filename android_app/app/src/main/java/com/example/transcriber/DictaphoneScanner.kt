package com.example.transcriber

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import java.io.File

/**
 * Обнаружение встроенных записей диктофона (задача 7).
 *
 * Три источника, объединяемых с дедупликацией:
 *  1. [scanMediaStore] — стандартный каталог Android (MediaStore.Audio).
 *  2. [scanKnownPaths] — известные папки диктофонов, включая скрытые на Xiaomi/MIUI,
 *     Samsung, Huawei, OPPO и т.п., где записи лежат вне MediaStore.
 *  3. [scanSafTree] — пользовательская папка через Storage Access Framework
 *     (для нестандартных/скрытых расположений, недоступных напрямую).
 */
object DictaphoneScanner {

    data class RecordingEntry(
        val uri: Uri,
        val displayName: String,
        val durationMs: Long,
        val sizeBytes: Long,
        val source: String,           // "MediaStore" / "MIUI" / "SAF" / ...
        val dateAddedSec: Long
    )

    /** Список известных папок диктофонов на разных прошивках. */
    private val KNOWN_PATHS: List<Pair<String, String>> = listOf(
        "MIUI" to "MIUI/sound_recorder",
        "MIUI Call" to "MIUI/sound_recorder/call_rec",
        "MIUI HyperOS" to "Music/recorder",            // HyperOS новое расположение
        "Xiaomi Record" to "Record",
        "Generic Recordings" to "Recordings",
        "Generic Audio/Record" to "Audio/Record",
        "Samsung Voice Recorder" to "Voice Recorder",
        "Huawei Record" to "Record/Huawei",
        "OPPO Recorder" to "Recorder",
        "Sony AudioRecorder" to "AudioRecorder"
    )

    fun scanAll(context: Context, safTreeUri: Uri? = null): List<RecordingEntry> {
        val results = mutableListOf<RecordingEntry>()
        results += scanMediaStore(context)
        results += scanKnownPaths()
        safTreeUri?.let { results += scanSafTree(it) }
        return results.distinctBy { it.displayName + it.sizeBytes }
            .sortedByDescending { it.dateAddedSec }
    }

    fun scanMediaStore(context: Context): List<RecordingEntry> = try {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.RELATIVE_PATH
        )
        val selection = "${MediaStore.Audio.Media.IS_PENDING} = 0"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        val out = mutableListOf<RecordingEntry>()
        context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val pathCol = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            while (cursor.moveToNext()) {
                val mime = cursor.getString(mimeCol) ?: continue
                if (!mime.startsWith("audio/")) continue
                val path = if (pathCol >= 0) cursor.getString(pathCol) ?: "" else ""
                // Считаем «диктофонной» записью всё, что лежит в типичных папках или имеет voice/recording в имени.
                val isVoicey = path.contains("record", ignoreCase = true) ||
                    path.contains("voice", ignoreCase = true) ||
                    path.contains("call", ignoreCase = true) ||
                    cursor.getString(nameCol).contains("record", ignoreCase = true) ||
                    cursor.getString(nameCol).contains("voice", ignoreCase = true)
                if (!isVoicey) continue
                val id = cursor.getLong(idCol)
                out += RecordingEntry(
                    uri = ContentUris.withAppendedId(collection, id),
                    displayName = cursor.getString(nameCol),
                    durationMs = cursor.getLong(durCol),
                    sizeBytes = cursor.getLong(sizeCol),
                    source = "MediaStore",
                    dateAddedSec = cursor.getLong(dateCol)
                )
            }
        }
        out
    } catch (e: Exception) {
        emptyList()
    }

    fun scanKnownPaths(): List<RecordingEntry> {
        val out = mutableListOf<RecordingEntry>()
        val external = Environment.getExternalStorageDirectory()
        for ((label, relative) in KNOWN_PATHS) {
            val dir = File(external, relative)
            if (!dir.exists() || !dir.isDirectory) continue
            dir.listFiles()?.forEach { file ->
                if (!file.isFile || !isAudioExt(file.extension)) return@forEach
                out += RecordingEntry(
                    uri = Uri.fromFile(file),
                    displayName = file.name,
                    durationMs = 0L,
                    sizeBytes = file.length(),
                    source = label,
                    dateAddedSec = file.lastModified() / 1000
                )
            }
        }
        return out
    }

    fun scanSafTree(treeUri: Uri): List<RecordingEntry> {
        val out = mutableListOf<RecordingEntry>()
        val root = DocumentFile.fromTreeUri(TranscriberApp.get(), treeUri) ?: return out
        walkSaf(root, out)
        return out
    }

    private fun walkSaf(dir: DocumentFile, out: MutableList<RecordingEntry>) {
        for (child in dir.listFiles()) {
            if (child.isDirectory) {
                walkSaf(child, out)
            } else if (isAudioExt(child.name?.substringAfterLast('.') ?: "")) {
                out += RecordingEntry(
                    uri = child.uri,
                    displayName = child.name ?: "unknown",
                    durationMs = 0L,
                    sizeBytes = child.length(),
                    source = "SAF",
                    dateAddedSec = child.lastModified() / 1000
                )
            }
        }
    }

    private fun isAudioExt(ext: String): Boolean = ext.lowercase() in AUDIO_EXTS

    private val AUDIO_EXTS = setOf(
        "mp3", "m4a", "wav", "aac", "ogg", "opus", "amr", "3gp", "flac", "wma"
    )
}
