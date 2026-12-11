@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package ru.omgtu.ryabchenko.publications.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import ru.omgtu.ryabchenko.publications.data.storage.storageOrNull

@Composable
internal actual fun ProvideLanguage(language: String?, content: @Composable () -> Unit) {
    remember(language) { setLanguage(language) }
    key(language) { content() }
}

@Composable
internal actual fun rememberExporter(): suspend (String) -> ExportResult = remember {
    { text ->
        storageOrNull {
            download(EXPORT_FILE_NAME, text)
            ExportResult.DownloadStarted
        } ?: ExportResult.Failed
    }
}

private fun setLanguage(value: String?): Unit = js("window.openaire.language(value)")
private fun download(name: String, text: String): Unit = js("window.openaire.download(name, text)")
