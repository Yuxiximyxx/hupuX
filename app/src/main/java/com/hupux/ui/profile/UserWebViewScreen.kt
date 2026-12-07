package com.hupux.ui.profile

import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.koin.androidx.compose.koinViewModel
import com.hupux.ui.components.HupuTopBar
import com.hupux.ui.theme.AppBg

@Composable
fun UserWebViewScreen(
    title: String,
    url: String,
    onBack: () -> Unit,
    vm: UserWebViewViewModel = koinViewModel()
) {
    Column(Modifier.fillMaxSize().background(AppBg)) {
        // 顶栏只换壳：MIUIX 顶栏（返回为玻璃圆钮），WebView 配置/回调逐字不动
        HupuTopBar(title = title, onBack = onBack)
        AndroidView(
            factory = { ctx ->
                val cookieManager = CookieManager.getInstance()
                cookieManager.setAcceptCookie(true)
                // 预置 cookie，让 SPA 页面以登录态加载
                val cookie = vm.effectiveCookie
                if (cookie.isNotEmpty()) {
                    listOf("hupu.com", "my.hupu.com", "bbs.hupu.com").forEach { domain ->
                        cookie.split(";").forEach { pair ->
                            cookieManager.setCookie(domain, pair.trim())
                        }
                    }
                    cookieManager.flush()
                }
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.userAgentString =
                        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) " +
                        "AppleWebKit/537.36 (KHTML, like Gecko) " +
                        "Chrome/124.0.0.0 Safari/537.36"
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = WebViewClient()
                    loadUrl(url)
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
