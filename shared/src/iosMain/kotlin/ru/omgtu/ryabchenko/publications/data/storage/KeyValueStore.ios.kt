package ru.omgtu.ryabchenko.publications.data.storage

import androidx.compose.runtime.Composable
import platform.Foundation.NSUserDefaults

@Composable
actual fun rememberKeyValueStore(): KeyValueStore = UserDefaultsStore

private object UserDefaultsStore : KeyValueStore {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun read(key: String) = defaults.stringForKey("openaire:$key")

    override fun write(key: String, value: String) {
        defaults.setObject(value, forKey = "openaire:$key")
    }
}
