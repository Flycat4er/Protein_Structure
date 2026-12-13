package org.example.proteinstructure.data.export

import android.os.Environment
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.example.proteinstructure.data.storage.AndroidStorageHolder

actual suspend fun exportTextFile(fileName: String, content: String): ExportResult =
    withContext(Dispatchers.IO) {
        try {
            val context = AndroidStorageHolder.contextOrNull()
                ?: return@withContext ExportResult.NotSupported
            // Общая папка «Загрузки» на Android 10+ требует MediaStore, поэтому
            // пишем в доступную приложению папку и показываем путь пользователю.
            val directory = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: context.filesDir
            if (!directory.exists()) {
                directory.mkdirs()
            }
            val file = File(directory, fileName)
            file.writeText(content, Charsets.UTF_8)
            ExportResult.SavedTo(file.absolutePath)
        } catch (e: Exception) {
            ExportResult.Failed(e.message ?: "unknown error")
        }
    }
