package org.example.proteinstructure.data.export

private fun downloadTextFile(fileName: String, content: String) {
    js("""
        (function(fileName, content) {
            try {
                const blob = new Blob([content], { type: 'text/csv;charset=utf-8' });
                const url = window.URL.createObjectURL(blob);
                const link = document.createElement('a');
                link.href = url;
                link.download = fileName;
                document.body.appendChild(link);
                link.click();
                document.body.removeChild(link);
                setTimeout(function () { window.URL.revokeObjectURL(url); }, 1000);
            } catch (e) {
                console.error(e);
                throw e;
            }
        })(fileName, content)
    """)
}

actual suspend fun exportTextFile(fileName: String, content: String): ExportResult {
    return try {
        downloadTextFile(fileName, content)
        ExportResult.Downloaded
    } catch (e: Throwable) {
        ExportResult.Failed(e.message ?: "download failed")
    }
}
