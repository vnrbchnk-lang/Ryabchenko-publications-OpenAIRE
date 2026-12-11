package ru.omgtu.ryabchenko.publications.data.storage

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberKeyValueStore(): KeyValueStore {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        val preferences = context.getSharedPreferences("openaire", Context.MODE_PRIVATE)
        object : KeyValueStore {
            override fun read(key: String) = preferences.getString(key, null)
            override fun write(key: String, value: String) {
                preferences.edit().putString(key, value).apply()
            }
        }
    }
}
