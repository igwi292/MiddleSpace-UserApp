package com.middlespace.admin.data.network

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.util.concurrent.ConcurrentHashMap

/**
 * OkHttp [CookieJar] that keeps the refresh cookie (HttpOnly) across process
 * restarts. Stored in EncryptedSharedPreferences so it isn't readable by other
 * apps or plaintext backups.
 *
 * Expired cookies are dropped on load, and any Set-Cookie with the same
 * name/domain/path replaces the previous value.
 */
class PersistentCookieJar(context: Context) : CookieJar {

    private val prefs: SharedPreferences = run {
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context.applicationContext,
            "middlespace_cookies",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    // key = "$domain|$path|$name"
    private val cache = ConcurrentHashMap<String, Cookie>()

    init {
        val now = System.currentTimeMillis()
        prefs.all.forEach { (key, raw) ->
            val serialized = raw as? String ?: return@forEach
            val url = keyToProbeUrl(key) ?: return@forEach
            val cookie = Cookie.parse(url, serialized) ?: return@forEach
            if (cookie.expiresAt < now) {
                prefs.edit().remove(key).apply()
            } else {
                cache[key] = cookie
            }
        }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val editor = prefs.edit()
        cookies.forEach { cookie ->
            val key = keyOf(cookie)
            if (cookie.expiresAt <= System.currentTimeMillis()) {
                cache.remove(key)
                editor.remove(key)
            } else {
                cache[key] = cookie
                editor.putString(key, cookie.toString())
            }
        }
        editor.apply()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        android.util.Log.d("CookieJar", "load for ${url.encodedPath}, cache size=${cache.size}")
        val now = System.currentTimeMillis()
        val matches = mutableListOf<Cookie>()
        val expired = mutableListOf<String>()
        cache.forEach { (key, cookie) ->
            if (cookie.expiresAt < now) {
                expired += key
            } else if (cookie.matches(url)) {
                matches += cookie
            }
        }
        if (expired.isNotEmpty()) {
            val editor = prefs.edit()
            expired.forEach {
                cache.remove(it)
                editor.remove(it)
            }
            editor.apply()
        }
        return matches
    }

    fun clear() {
        cache.clear()
        prefs.edit().clear().apply()
    }

    private fun keyOf(cookie: Cookie): String =
        "${cookie.domain}|${cookie.path}|${cookie.name}"

    private fun keyToProbeUrl(key: String): HttpUrl? {
        val parts = key.split("|", limit = 3)
        if (parts.size != 3) return null
        val (domain, path, _) = parts
        return HttpUrl.Builder()
            .scheme("https")
            .host(domain)
            .encodedPath(if (path.startsWith("/")) path else "/$path")
            .build()
    }
}
