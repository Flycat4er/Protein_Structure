package org.example.proteinstructure.data.storage

private fun jsHasItem(key: String): Boolean {
    val result = js("Boolean(function(){ try { return window.localStorage.getItem(key) !== null; } catch(e) { return false; } }())")
    return result == true
}

private fun jsGetItem(key: String): String {
    return js("(function(){ try { return window.localStorage.getItem(key) || ''; } catch(e) { return ''; } })()").toString()
}

private fun jsSetItem(key: String, value: String) {
    js("try { window.localStorage.setItem(key, value); } catch(e) { console.error(e); }")
}

private fun jsRemoveItem(key: String) {
    js("try { window.localStorage.removeItem(key); } catch(e) { console.error(e); }")
}

private class JsKeyValueStore : KeyValueStore {
    override fun getString(key: String): String? {
        return if (jsHasItem(key)) jsGetItem(key) else null
    }

    override fun putString(key: String, value: String) {
        jsSetItem(key, value)
    }

    override fun remove(key: String) {
        jsRemoveItem(key)
    }
}

actual fun createKeyValueStore(): KeyValueStore = JsKeyValueStore()
