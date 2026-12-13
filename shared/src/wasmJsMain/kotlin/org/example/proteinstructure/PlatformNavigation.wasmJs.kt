package org.example.proteinstructure

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun wasmGetLocationHash(): String = js("""
    (function() {
        try {
            return window.location.hash || '';
        } catch (e) {
            return '';
        }
    })()
""")

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun wasmSetLocationHash(newHash: String): Unit = js("""{
    try {
        if (window.location.hash !== newHash) {
            window.location.hash = newHash;
        }
    } catch (e) {}
}""")

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun wasmAddHashChangeListener(callback: (String) -> Unit): () -> Unit {
    val listener = registerHashChangeJs(callback)
    return { unregisterHashChangeJs(listener) }
}

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun registerHashChangeJs(callback: (String) -> Unit): JsAny = js("""
    (function(cb) {
        var handler = function() {
            try {
                cb(window.location.hash || '');
            } catch (e) {}
        };
        window.addEventListener('hashchange', handler);
        return handler;
    })(callback)
""")

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun unregisterHashChangeJs(handler: JsAny): Unit = js("""{
    try {
        window.removeEventListener('hashchange', handler);
    } catch (e) {}
}""")

actual fun readInitialScreen(): Screen = parseRouteHash(wasmGetLocationHash())

actual fun syncBrowserRoute(screen: Screen) {
    wasmSetLocationHash(formatRouteHash(screen))
}

actual fun subscribeBrowserRouteChange(onScreenChanged: (Screen) -> Unit): () -> Unit {
    return wasmAddHashChangeListener { hash ->
        onScreenChanged(parseRouteHash(hash))
    }
}
