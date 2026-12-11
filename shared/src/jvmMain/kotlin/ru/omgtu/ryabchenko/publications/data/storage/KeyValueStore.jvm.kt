package ru.omgtu.ryabchenko.publications.data.storage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

@Composable
actual fun rememberKeyValueStore(): KeyValueStore = remember {
    FileKeyValueStore(Path.of(System.getProperty("user.home"), ".openaire"))
}

internal class FileKeyValueStore(private val directory: Path) : KeyValueStore {
    override fun read(key: String): String? =
        directory.resolve(key).takeIf { Files.exists(it) }?.let { Files.readString(it) }

    override fun write(key: String, value: String) {
        Files.createDirectories(directory)
        val temp = Files.createTempFile(directory, "$key-", ".tmp")
        val destination = directory.resolve(key)
        try {
            Files.writeString(temp, value)
            try {
                Files.move(temp, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temp, destination, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temp)
        }
    }
}
