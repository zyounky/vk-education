package com.example.vkeducation.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenshotUrlsConverterTest {
    private val converter = ScreenshotUrlsConverter()

    @Test
    fun roundTripsSpecialCharactersAndPreservesOrderAndDuplicates() {
        val urls = listOf(
            "https://example.com/скриншот.png?caption=\"café 📚\"&path=\\folder",
            "https://example.com/another.png",
            "https://example.com/another.png"
        )

        assertEquals(urls, converter.fromJson(converter.toJson(urls)))
    }

    @Test
    fun storesAnEmptyListAsAnEmptyJsonArray() {
        assertEquals("[]", converter.toJson(emptyList()))
        assertEquals(emptyList<String>(), converter.fromJson("[]"))
    }
}
