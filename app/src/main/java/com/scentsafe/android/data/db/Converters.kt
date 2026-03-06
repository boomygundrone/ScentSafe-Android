package com.scentsafe.android.data.db

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.scentsafe.android.model.AlertnessEvent
import com.scentsafe.android.model.AlertnessEventType

class Converters {

    private val gson = Gson()

    @TypeConverter
    fun fromEventList(events: List<AlertnessEvent>): String = gson.toJson(events)

    @TypeConverter
    fun toEventList(json: String): List<AlertnessEvent> {
        val type = object : TypeToken<List<AlertnessEvent>>() {}.type
        return try {
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromEventType(type: AlertnessEventType): String = type.raw

    @TypeConverter
    fun toEventType(raw: String): AlertnessEventType = AlertnessEventType.fromRaw(raw)
}
