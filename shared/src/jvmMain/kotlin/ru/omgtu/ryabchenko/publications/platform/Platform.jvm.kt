package ru.omgtu.ryabchenko.publications.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.omgtu.ryabchenko.publications.data.storage.storageOrNull

@Composable
internal actual fun ProvideLanguage(language: String?, content: @Composable () -> Unit) {
    remember(language) { language?.let { Locale.setDefault(Locale.forLanguageTag(it)) } }
    key(language) { content() }
}

@Composable
internal actual fun rememberExporter(): suspend (String) -> ExportResult = remember {
    { text ->
        withContext(Dispatchers.IO) {
            storageOrNull {
                val file = File(System.getProperty("user.home"), EXPORT_FILE_NAME)
                file.writeText(text)
                ExportResult.Saved(file.absolutePath)
            } ?: ExportResult.Failed
        }
    }
}
