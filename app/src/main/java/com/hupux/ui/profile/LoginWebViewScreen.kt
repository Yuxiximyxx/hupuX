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
fun LoginWebViewScreen(
    onLoginSuccess: () -> Unit,
    onBack: () -> Unit,
    vm: LoginWebViewViewModel = koinViewModel()
) {
    Column(Modifier.fillMaxSize().background(AppBg)) {
        // 顶栏只换壳：MIUIX 顶栏（返回为玻璃圆钮），WebView 配置/回调逐字不动
        HupuTopBar(title = "登录虎扑", onBack = onBack)
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled  = true
                    settings.domStorageEnabled  = true
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView, url: String) {
                            if (!url.contains("passport.hupu.com")) {
                                val cookie = CookieManager.getInstance().getCookie("hupu.com")
                                if (!cookie.isNullOrEmpty() && "u=" in cookie) {
                                    vm.saveCookie(cookie)
                                    onLoginSuccess()
                                }
                            }
                        }
                    }
                    loadUrl("https://passport.hupu.com/pc/login?project=www&from=pc")
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
