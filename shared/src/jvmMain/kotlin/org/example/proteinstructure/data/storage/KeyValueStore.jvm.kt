package org.example.proteinstructure.data.storage

import java.io.File

private class JvmKeyValueStore(
    private val storageDir: File = File(System.getProperty("user.home"), ".proteinstructure/storage"),
) : KeyValueStore {
    private val lock = Any()

    override fun getString(key: String): String? = synchronized(lock) {
        try {
            val file = fileForKey(key)
            if (!file.exists()) return null
            file.readText(Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    override fun putString(key: String, value: String) = synchronized(lock) {
        try {
            if (!storageDir.exists()) {
                storageDir.mkdirs()
            }
            fileForKey(key).writeText(value, Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    override fun remove(key: String) = synchronized(lock) {
        try {
            val file = fileForKey(key)
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {
        }
    }

    private fun fileForKey(key: String): File {
        val hexKey = key.encodeToByteArray().joinToString("") { byte ->
            byte.toUByte().toString(16).padStart(2, '0')
        }
        return File(storageDir, "$hexKey.dat")
    }
}

actual fun createKeyValueStore(): KeyValueStore = JvmKeyValueStore()
