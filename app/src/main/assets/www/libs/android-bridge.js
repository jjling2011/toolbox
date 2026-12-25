(function () {
    if (window.chrome && window.chrome.webview) {
        return
    }
    if (!window.AndroidBridge) {
        console.warn("AndroidBridge not injected")
        return
    }

    var listeners = []

    function dispatch(data) {
        var event = { data: data }
        listeners.slice().forEach(function (handler) {
            try {
                handler(event)
            } catch (e) {
                console.error(e)
            }
        })
    }

    window.AndroidBridge.onmessage = function (event) {
        var data = event && event.data
        if (typeof data === "string") {
            try {
                data = JSON.parse(data)
            } catch (e) {
                // 保留原始字符串
            }
        }
        dispatch(data)
    }

    window.chrome = window.chrome || {}
    window.chrome.webview = {
        addEventListener: function (type, handler) {
            if (type === "message") {
                listeners.push(handler)
            }
        },
        removeEventListener: function (type, handler) {
            if (type !== "message") return
            var idx = listeners.indexOf(handler)
            if (idx >= 0) {
                listeners.splice(idx, 1)
            }
        },
        postMessage: function (data) {
            window.AndroidBridge.postMessage(data)
        }
    }
})()