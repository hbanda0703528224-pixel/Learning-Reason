package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream

class FileStorageHelper(context: Context) {
    private val appContext = context.applicationContext

    fun createRecentFile(fileName: String, content: String): File {
        val recentDir = File(appContext.filesDir, "recent").apply { mkdirs() }
        val targetFile = File(recentDir, "${System.currentTimeMillis()}_${sanitizeFileName(fileName)}")
        targetFile.writeText(content)
        return targetFile
    }

    fun createQueuedFile(fileName: String, content: String): File {
        val queueDir = File(appContext.filesDir, "batch_queue").apply { mkdirs() }
        val targetFile = File(queueDir, "${System.currentTimeMillis()}_${sanitizeFileName(fileName)}")
        targetFile.writeText(content)
        return targetFile
    }

    fun copyUriToRecent(uri: Uri, displayName: String, errorMsg: String): File {
        val recentDir = File(appContext.filesDir, "recent").apply { mkdirs() }
        val safeName = sanitizeFileName(displayName)
        val outFile = File(recentDir, "${System.currentTimeMillis()}_$safeName")
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        } ?: error(errorMsg)
        return outFile
    }

    fun copyUriToQueue(uri: Uri, displayName: String, index: Int): File? {
        val queueDir = File(appContext.filesDir, "batch_queue").apply { mkdirs() }
        val outFile = File(queueDir, "${System.currentTimeMillis()}_${index}_${sanitizeFileName(displayName)}")
        return runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unavailable stream")
            outFile
        }.getOrNull()
    }

    fun freshWorkDir(): File {
        return File(appContext.cacheDir, "decompile_work").apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }
    }

    fun resolveDisplayName(uri: Uri): String? {
        if (uri.scheme == "content") {
            runCatching {
                appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && idx != -1) {
                        return cursor.getString(idx)
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    fun appContextForBatch(): Context = appContext

    private fun sanitizeFileName(name: String): String {
        return name.replace(Regex("[^A-Za-z0-9._-]"), "_")
    }
}
