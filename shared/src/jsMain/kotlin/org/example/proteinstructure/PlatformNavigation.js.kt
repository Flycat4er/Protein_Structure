package org.example.proteinstructure

private fun jsGetLocationHash(): String {
    return js("(function(){ try { return window.location.hash || ''; } catch(e) { return ''; } })()").toString()
}

private fun jsSetLocationHash(newHash: String) {
    js("try { if (window.location.hash !== newHash) { window.location.hash = newHash; } } catch(e) {}")
}

actual fun readInitialScreen(): Screen = parseRouteHash(jsGetLocationHash())

actual fun syncBrowserRoute(screen: Screen) {
    jsSetLocationHash(formatRouteHash(screen))
}

actual fun subscribeBrowserRouteChange(onScreenChanged: (Screen) -> Unit): () -> Unit {
    val handler: dynamic = js("""
        (function(cb) {
            var fn = function() {
                try {
                    cb(window.location.hash || '');
                } catch(e) {}
            };
            window.addEventListener('hashchange', fn);
            return fn;
        })
    """)({ hash: String -> onScreenChanged(parseRouteHash(hash)) })

    return {
        js("try { window.removeEventListener('hashchange', handler); } catch(e) {}")
    }
}
