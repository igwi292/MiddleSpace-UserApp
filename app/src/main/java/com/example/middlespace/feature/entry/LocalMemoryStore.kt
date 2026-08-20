package com.example.middlespace.feature.entry

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

data class MyMemory(
    val id: String,
    val placeSlug: String,
    val placeName: String,
    val authorNickname: String,
    val content: String,
    val status: String,
    val createdAtMillis: Long,
)

class LocalMemoryStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun load(): List<MyMemory> {
        val raw = preferences.getString(KEY_MEMORIES, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(
                        MyMemory(
                            id = item.getString("id"),
                            placeSlug = item.getString("place_slug"),
                            placeName = item.getString("place_name"),
                            authorNickname = item.getString("author_nickname"),
                            content = item.getString("content"),
                            status = item.optString("status", "APPROVED"),
                            createdAtMillis = item.getLong("created_at_millis"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(memories: List<MyMemory>) {
        val array = JSONArray()
        memories.forEach { memory ->
            array.put(
                JSONObject()
                    .put("id", memory.id)
                    .put("place_slug", memory.placeSlug)
                    .put("place_name", memory.placeName)
                    .put("author_nickname", memory.authorNickname)
                    .put("content", memory.content)
                    .put("status", memory.status)
                    .put("created_at_millis", memory.createdAtMillis),
            )
        }
        preferences.edit { putString(KEY_MEMORIES, array.toString()) }
    }

    private companion object {
        const val PREFERENCES_NAME = "middle_space_local_memories"
        const val KEY_MEMORIES = "memories"
    }
}
