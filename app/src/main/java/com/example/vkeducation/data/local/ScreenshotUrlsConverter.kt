package com.example.vkeducation.data.local

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class ScreenshotUrlsConverter {
    private val gson = Gson()
    private val listType = object : TypeToken<List<String>>() {}.type

    @TypeConverter
    fun toJson(urls: List<String>): String = gson.toJson(urls)

    @TypeConverter
    fun fromJson(json: String): List<String> = gson.fromJson(json, listType)
}
