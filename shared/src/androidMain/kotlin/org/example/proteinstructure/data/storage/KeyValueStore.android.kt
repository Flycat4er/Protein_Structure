package org.example.proteinstructure.data.storage

import android.content.Context
import android.content.SharedPreferences

object AndroidStorageHolder {
    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    internal fun contextOrNull(): Context? = appContext
}

private class AndroidKeyValueStore(
    private val prefs: SharedPreferences,
) : KeyValueStore {
    override fun getString(key: String): String? {
        return try {
            prefs.getString(key, null)
        } catch (_: Exception) {
            null
        }
    }

    override fun putString(key: String, value: String) {
        try {
            prefs.edit().putString(key, value).apply()
        } catch (_: Exception) {
        }
    }

    override fun remove(key: String) {
        try {
            prefs.edit().remove(key).apply()
        } catch (_: Exception) {
        }
    }
}

actual fun createKeyValueStore(): KeyValueStore {
    val context = AndroidStorageHolder.contextOrNull() ?: return InMemoryKeyValueStore()
    val prefs = context.getSharedPreferences("protein_structure_prefs", Context.MODE_PRIVATE)
    return AndroidKeyValueStore(prefs)
}
