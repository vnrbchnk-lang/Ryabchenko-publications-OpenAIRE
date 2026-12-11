package ru.omgtu.ryabchenko.publications.platform

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.omgtu.ryabchenko.publications.data.storage.storageOrNull

@Composable
internal actual fun ProvideLanguage(language: String?, content: @Composable () -> Unit) {
    val current = LocalConfiguration.current
    val localized = remember(current, language) {
        if (language == null) current else Configuration(current).apply { setLocale(Locale.forLanguageTag(language)) }
    }
    CompositionLocalProvider(LocalConfiguration provides localized, content = content)
}

@Composable
internal actual fun rememberExporter(): suspend (String) -> ExportResult {
    val directory = LocalContext.current.filesDir
    return remember(directory) {
        { text ->
            withContext(Dispatchers.IO) {
                storageOrNull {
                    val file = File(directory, EXPORT_FILE_NAME)
                    file.writeText(text)
                    ExportResult.Saved(file.absolutePath)
                } ?: ExportResult.Failed
            }
        }
    }
}
