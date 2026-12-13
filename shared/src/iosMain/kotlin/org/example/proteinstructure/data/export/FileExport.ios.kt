package org.example.proteinstructure.data.export

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.writeToFile

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual suspend fun exportTextFile(fileName: String, content: String): ExportResult {
    return try {
        val documents = NSSearchPathForDirectoriesInDomains(
            NSDocumentDirectory,
            NSUserDomainMask,
            true,
        ).firstOrNull() as? String ?: return ExportResult.NotSupported

        val path = "$documents/$fileName"
        val nsString = NSString.create(string = content)
        val written = nsString.writeToFile(
            path = path,
            atomically = true,
            encoding = NSUTF8StringEncoding,
            error = null,
        )

        if (written) {
            ExportResult.SavedTo(path)
        } else {
            ExportResult.Failed("write failed")
        }
    } catch (e: Exception) {
        ExportResult.Failed(e.message ?: "unknown error")
    }
}
