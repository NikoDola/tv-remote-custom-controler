package com.nikola.tvkeyremote.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/**
 * Saves/loads a JSON backup of all profiles and mappings.
 * Android 10+ : the TV's Download folder (via MediaStore, no permission needed).
 * Android 8/9 : the app's own external folder (path is shown to the user).
 */
object BackupManager {

    private const val FILE_NAME = "TVKeyRemote-backup.json"

    /** Returns a human-readable location on success. */
    fun export(context: Context, jsonText: String): Result<String> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            // Replace any previous backup we created.
            resolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.MediaColumns._ID),
                "${MediaStore.MediaColumns.DISPLAY_NAME}=?",
                arrayOf(FILE_NAME),
                null,
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    runCatching {
                        resolver.delete(
                            ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cursor.getLong(0)),
                            null, null,
                        )
                    }
                }
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, FILE_NAME)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create the backup file")
            resolver.openOutputStream(uri)?.use { it.write(jsonText.toByteArray()) }
                ?: error("Could not write the backup file")
            "the TV's Download folder ($FILE_NAME)"
        } else {
            val dir = context.getExternalFilesDir(null) ?: context.filesDir
            val file = File(dir, FILE_NAME)
            file.writeText(jsonText)
            file.absolutePath
        }
    }

    /** Returns the JSON text of the newest backup found. */
    fun import(context: Context): Result<String> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            var bestId = -1L
            var bestDate = -1L
            resolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_MODIFIED),
                "${MediaStore.MediaColumns.DISPLAY_NAME}=?",
                arrayOf(FILE_NAME),
                null,
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val date = cursor.getLong(1)
                    if (date > bestDate) {
                        bestDate = date
                        bestId = cursor.getLong(0)
                    }
                }
            }
            if (bestId < 0) error("No backup file found in the Download folder")
            val uri = ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, bestId)
            resolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                ?: error("Could not read the backup file")
        } else {
            val file = File(context.getExternalFilesDir(null) ?: context.filesDir, FILE_NAME)
            if (!file.exists()) error("No backup file found")
            file.readText()
        }
    }
}
