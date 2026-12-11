package ru.omgtu.ryabchenko.publications.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.writeToFile

@Composable
internal actual fun ProvideLanguage(language: String?, content: @Composable () -> Unit) {
    remember(language) {
        language?.let { NSUserDefaults.standardUserDefaults.setObject(listOf(it), forKey = "AppleLanguages") }
    }
    key(language) { content() }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
@Composable
internal actual fun rememberExporter(): suspend (String) -> ExportResult = remember {
    { text ->
        withContext(Dispatchers.Default) {
            val directory = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
                .firstOrNull() as? String
            if (directory == null) {
                ExportResult.Failed
            } else {
                val path = "$directory/$EXPORT_FILE_NAME"
                if (NSString.create(string = text).writeToFile(path, true, NSUTF8StringEncoding, null)) {
                    ExportResult.Saved(path)
                } else {
                    ExportResult.Failed
                }
            }
        }
    }
}
