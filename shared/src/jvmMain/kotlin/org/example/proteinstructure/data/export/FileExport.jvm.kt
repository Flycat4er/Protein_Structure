package org.example.proteinstructure.data.export

import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual suspend fun exportTextFile(fileName: String, content: String): ExportResult =
    withContext(Dispatchers.IO) {
        try {
            val home = File(System.getProperty("user.home") ?: ".").absoluteFile
            val downloads = File(home, "Downloads")
            val directory = if (downloads.isDirectory && downloads.canWrite()) downloads else home
            val file = File(directory, fileName)
            file.writeText(content, Charsets.UTF_8)
            ExportResult.SavedTo(file.absolutePath)
        } catch (e: Exception) {
            ExportResult.Failed(e.message ?: "unknown error")
        }
    }
