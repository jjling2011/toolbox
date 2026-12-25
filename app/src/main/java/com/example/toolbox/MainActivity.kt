package com.example.toolbox

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewClientCompat
import androidx.webkit.WebViewCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var repository: DictRepository
    private val executor = Executors.newSingleThreadExecutor()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)

        val dbFile = copyDictDbIfNeeded()
        repository = DictRepository(dbFile)

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.settings.allowContentAccess = true
        webView.settings.mediaPlaybackRequiresUserGesture = false
        WebView.setWebContentsDebuggingEnabled(true)

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        webView.webViewClient = object : WebViewClientCompat() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? {
                return assetLoader.shouldInterceptRequest(request.url)
            }
        }

        // 网页中会暴露 window.AndroidBridge
        WebViewCompat.addWebMessageListener(
            webView,
            "AndroidBridge",
            setOf("https://appassets.androidplatform.net")
        ) { view, message, _, _, replyProxy ->
            val data = message.data
            if (data == null) {
                replyProxy.postMessage("[]")
                return@addWebMessageListener
            }

            executor.execute {
                val result = handleBridgeMessage(data)
                view.post {
                    replyProxy.postMessage(result)
                }
            }
        }

        webView.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")
    }

    override fun onDestroy() {
        executor.shutdown()
        webView.destroy()
        super.onDestroy()
    }

    private fun copyDictDbIfNeeded(): File {
        val prefs = getSharedPreferences("toolbox_prefs", MODE_PRIVATE)
        val target = getDatabasePath("dict.db")

        if (prefs.getBoolean("dict_db_ready", false) && target.exists()) {
            return target
        }

        target.parentFile?.mkdirs()
        assets.open("dict.db").use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output)
            }
        }
        prefs.edit().putBoolean("dict_db_ready", true).apply()
        return target
    }

    private fun handleBridgeMessage(message: String): String {
        return try {
            val obj = JSONObject(message)
            val tag = obj.optString("tag")
            val req = obj.optJSONObject("req") ?: JSONObject()
            repository.handleWebRequest(tag, req)
        } catch (e: Exception) {
            Log.e("Toolbox", "handleBridgeMessage failed", e)
            JSONArray().put(
                JSONObject()
                    .put("word", "error")
                    .put("translation", e.message ?: "unknown error")
            ).toString()
        }
    }
}