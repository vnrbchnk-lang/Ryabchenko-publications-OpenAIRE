package ru.omgtu.ryabchenko.publications.platform

import androidx.compose.runtime.Composable

@Composable
internal expect fun ProvideLanguage(language: String?, content: @Composable () -> Unit)

@Composable
internal expect fun rememberExporter(): suspend (String) -> ExportResult

internal sealed interface ExportResult {
    data class Saved(val path: String) : ExportResult
    data object DownloadStarted : ExportResult
    data object Failed : ExportResult
}

internal const val EXPORT_FILE_NAME = "openaire-favorites.txt"
