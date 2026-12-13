package org.example.proteinstructure.data.export

/** Имя файла, который получает пользователь при экспорте избранного. */
const val FAVORITES_FILE_NAME = "protein_favorites.csv"

/**
 * Записать текстовый файл средствами платформы.
 *
 * Реализация выбирается при сборке через `expect`/`actual`:
 * - Desktop JVM и Android пишут файл на диск и возвращают путь;
 * - Web (WasmJS и JS) собирает Blob и отдаёт его браузеру на скачивание;
 * - iOS пишет файл в Documents.
 */
expect suspend fun exportTextFile(fileName: String, content: String): ExportResult
