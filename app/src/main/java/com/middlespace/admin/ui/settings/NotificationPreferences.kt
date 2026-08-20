package com.middlespace.admin.ui.settings

import android.content.Context
import android.content.SharedPreferences

/**
 * 알림 토글 로컬 저장소. 실제 푸시 등록/해제 로직은 아직 미구현이라 값만 저장한다 —
 * 추후 FCM 토큰 등록/해제 시 이 저장값을 서버에 동기화하면 된다.
 */
class NotificationPreferences(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var arAnchorEnabled: Boolean
        get() = prefs.getBoolean(KEY_AR_ANCHOR, true)
        set(value) { prefs.edit().putBoolean(KEY_AR_ANCHOR, value).apply() }

    var guestbookEnabled: Boolean
        get() = prefs.getBoolean(KEY_GUESTBOOK, true)
        set(value) { prefs.edit().putBoolean(KEY_GUESTBOOK, value).apply() }

    private companion object {
        const val FILE = "middlespace_notifications"
        const val KEY_AR_ANCHOR = "ar_anchor_enabled"
        const val KEY_GUESTBOOK = "guestbook_enabled"
    }
}
