package com.pixora.app.data.local

import androidx.room.TypeConverter
import org.json.JSONArray

/**
 * Room TypeConverters for immutable list snapshots in [com.pixora.app.data.local.entity.ShareHistoryEntity].
 * Uses Android's built-in [JSONArray] for lossless escaping of commas, quotes, and unicode names.
 */
class PixoraTypeConverters {

    @TypeConverter
    fun fromStringList(values: List<String>?): String {
        val jsonArray = JSONArray()
        values.orEmpty().forEach { jsonArray.put(it) }
        return jsonArray.toString()
    }

    @TypeConverter
    fun toStringList(serialized: String?): List<String> {
        if (serialized.isNullOrBlank()) return emptyList()
        return runCatching {
            val jsonArray = JSONArray(serialized)
            List(jsonArray.length()) { index -> jsonArray.optString(index, "") }
        }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromLongList(values: List<Long>?): String {
        val jsonArray = JSONArray()
        values.orEmpty().forEach { jsonArray.put(it) }
        return jsonArray.toString()
    }

    @TypeConverter
    fun toLongList(serialized: String?): List<Long> {
        if (serialized.isNullOrBlank()) return emptyList()
        return runCatching {
            val jsonArray = JSONArray(serialized)
            buildList(jsonArray.length()) {
                for (index in 0 until jsonArray.length()) {
                    add(jsonArray.optLong(index))
                }
            }
        }.getOrDefault(emptyList())
    }
}
