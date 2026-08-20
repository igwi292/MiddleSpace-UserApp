package com.middlespace.admin.ui.common

import com.middlespace.admin.BuildConfig

/**
 * 사용자 메시지 뒤에 디버그 빌드에서만 실제 예외 정보를 붙여 준다.
 * 파싱 실패·404·타임아웃처럼 원인 파악이 필요한 상황에서 로그를 뒤지지
 * 않고 화면에서 바로 확인할 수 있게 하는 용도. 릴리즈에서는 사용자 문구만
 * 노출하여 내부 구조가 새어나가지 않도록 한다.
 */
fun buildErrorMessage(userMessage: String, throwable: Throwable): String {
    if (!BuildConfig.DEBUG) return userMessage
    val detail = throwable.message?.take(300) ?: throwable::class.simpleName ?: "unknown"
    return "$userMessage\n\n[DEBUG] ${throwable::class.simpleName}: $detail"
}
