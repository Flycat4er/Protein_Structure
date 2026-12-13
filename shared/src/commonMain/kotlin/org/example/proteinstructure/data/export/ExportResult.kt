package org.example.proteinstructure.data.export

/**
 * Чем закончился экспорт файла.
 *
 * «Файл» на разных платформах значит разное: на Desktop и Android он ложится
 * на диск и путь известен, в браузере файловой системы нет — файл отдаётся
 * браузеру на скачивание, и приложение не узнаёт, куда он попал.
 */
sealed interface ExportResult {
    /** Файл записан на диск по пути [path]. */
    data class SavedTo(val path: String) : ExportResult

    /** Файл отдан браузеру на скачивание. */
    data object Downloaded : ExportResult

    /** На этой платформе записать файл нечем. */
    data object NotSupported : ExportResult

    /** Экспортировать нечего: данные избранного недоступны. */
    data object NoData : ExportResult

    /** Записать пытались, но не вышло: нет места, нет прав. */
    data class Failed(val reason: String) : ExportResult
}
