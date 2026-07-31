package com.example.middlespace

import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NextJsWebView()
        }
    }
}

@Composable
fun NextJsWebView() {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                // Next.js 구동을 위해 자바스크립트 허용
                settings.javaScriptEnabled = true
                // 외부 크롬 창이 아닌 앱 내부에서 열기
                webViewClient = WebViewClient()

                // ★ 여기에 아까 cmd 창에서 찾으신 본인의 IPv4 주소를 넣으세요! ★
                // 예시: loadUrl("http://192.168.0.15:3000")
                loadUrl("http://192.168.0.6:3000/")
            }
        }
    )
}