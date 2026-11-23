package com.example.vkeducation.data

import com.example.vkeducation.domain.model.AppInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class AppMapperTest {
    private val mapper = AppMapper()

    @Test
    fun mapsEveryDtoFieldToDomain() {
        val dto = AppDto(
            id = "fa2e31b8-1234-4cf7-9914-108a170a1b01",
            name = "QuickNote",
            description = "Capture ideas",
            category = "Productivity",
            iconUrl = "https://example.com/quicknote.png"
        )

        assertEquals(
            AppInfo(
                id = "fa2e31b8-1234-4cf7-9914-108a170a1b01",
                name = "QuickNote",
                description = "Capture ideas",
                category = "Productivity",
                iconUrl = "https://example.com/quicknote.png"
            ),
            mapper.map(dto)
        )
    }

    @Test
    fun preservesNullIconWhenMappingDtoToDomain() {
        val dto = AppDto(
            id = "0",
            name = "Offline Notes",
            description = "An app without an image",
            category = "Notes",
            iconUrl = null
        )

        assertEquals(
            AppInfo(
                id = "0",
                name = "Offline Notes",
                description = "An app without an image",
                category = "Notes",
                iconUrl = null
            ),
            mapper.map(dto)
        )
    }

    @Test
    fun preservesEmptyStringsWhenMappingDtoToDomain() {
        val dto = AppDto(
            id = "",
            name = "",
            description = "",
            category = "",
            iconUrl = ""
        )

        assertEquals(
            AppInfo(
                id = "",
                name = "",
                description = "",
                category = "",
                iconUrl = ""
            ),
            mapper.map(dto)
        )
    }

    @Test
    fun preservesWhitespaceWhenMappingDtoToDomain() {
        val dto = AppDto(
            id = "  note-1  ",
            name = " Notes ",
            description = " First line\nSecond line\t ",
            category = "  ",
            iconUrl = " https://example.com/icon.png "
        )

        assertEquals(
            AppInfo(
                id = "  note-1  ",
                name = " Notes ",
                description = " First line\nSecond line\t ",
                category = "  ",
                iconUrl = " https://example.com/icon.png "
            ),
            mapper.map(dto)
        )
    }

    @Test
    fun preservesUnicodeWhenMappingDtoToDomain() {
        val dto = AppDto(
            id = "заметки-应用-📝",
            name = "Заметки 日本語",
            description = "Идеи 🧑‍💻, café и cafe\u0301",
            category = "Работа и учёба",
            iconUrl = "https://пример.рф/иконка.png"
        )

        assertEquals(
            AppInfo(
                id = "заметки-应用-📝",
                name = "Заметки 日本語",
                description = "Идеи 🧑‍💻, café и cafe\u0301",
                category = "Работа и учёба",
                iconUrl = "https://пример.рф/иконка.png"
            ),
            mapper.map(dto)
        )
    }

    @Test
    fun preservesSpecialIdAndUrlWhenMappingDtoToDomain() {
        val dto = AppDto(
            id = "app/section?id=1&variant=a+b#details",
            name = "Tools & Notes",
            description = "Quoted \"title\" and path C:\\notes",
            category = "Tools/Notes",
            iconUrl = "https://example.com/a%2Fb.png?label=a%20b&token=x+y%3D#preview"
        )

        assertEquals(
            AppInfo(
                id = "app/section?id=1&variant=a+b#details",
                name = "Tools & Notes",
                description = "Quoted \"title\" and path C:\\notes",
                category = "Tools/Notes",
                iconUrl = "https://example.com/a%2Fb.png?label=a%20b&token=x+y%3D#preview"
            ),
            mapper.map(dto)
        )
    }

    @Test
    fun mapsEveryDomainFieldToDto() {
        val app = AppInfo(
            id = "fa2e31b8-1234-4cf7-9914-108a170a1b01",
            name = "QuickNote",
            description = "Capture ideas",
            category = "Productivity",
            iconUrl = "https://example.com/quicknote.png"
        )

        assertEquals(
            AppDto(
                id = "fa2e31b8-1234-4cf7-9914-108a170a1b01",
                name = "QuickNote",
                description = "Capture ideas",
                category = "Productivity",
                iconUrl = "https://example.com/quicknote.png"
            ),
            mapper.toDto(app)
        )
    }

    @Test
    fun preservesNullIconWhenMappingDomainToDto() {
        val app = AppInfo(
            id = "0",
            name = "Offline Notes",
            description = "An app without an image",
            category = "Notes",
            iconUrl = null
        )

        assertEquals(
            AppDto(
                id = "0",
                name = "Offline Notes",
                description = "An app without an image",
                category = "Notes",
                iconUrl = null
            ),
            mapper.toDto(app)
        )
    }

    @Test
    fun preservesEmptyStringsWhenMappingDomainToDto() {
        val app = AppInfo(
            id = "",
            name = "",
            description = "",
            category = "",
            iconUrl = ""
        )

        assertEquals(
            AppDto(
                id = "",
                name = "",
                description = "",
                category = "",
                iconUrl = ""
            ),
            mapper.toDto(app)
        )
    }

    @Test
    fun preservesWhitespaceWhenMappingDomainToDto() {
        val app = AppInfo(
            id = "  note-1  ",
            name = " Notes ",
            description = " First line\nSecond line\t ",
            category = "  ",
            iconUrl = " https://example.com/icon.png "
        )

        assertEquals(
            AppDto(
                id = "  note-1  ",
                name = " Notes ",
                description = " First line\nSecond line\t ",
                category = "  ",
                iconUrl = " https://example.com/icon.png "
            ),
            mapper.toDto(app)
        )
    }

    @Test
    fun preservesUnicodeWhenMappingDomainToDto() {
        val app = AppInfo(
            id = "заметки-应用-📝",
            name = "Заметки 日本語",
            description = "Идеи 🧑‍💻, café и cafe\u0301",
            category = "Работа и учёба",
            iconUrl = "https://пример.рф/иконка.png"
        )

        assertEquals(
            AppDto(
                id = "заметки-应用-📝",
                name = "Заметки 日本語",
                description = "Идеи 🧑‍💻, café и cafe\u0301",
                category = "Работа и учёба",
                iconUrl = "https://пример.рф/иконка.png"
            ),
            mapper.toDto(app)
        )
    }

    @Test
    fun preservesSpecialIdAndUrlWhenMappingDomainToDto() {
        val app = AppInfo(
            id = "app/section?id=1&variant=a+b#details",
            name = "Tools & Notes",
            description = "Quoted \"title\" and path C:\\notes",
            category = "Tools/Notes",
            iconUrl = "https://example.com/a%2Fb.png?label=a%20b&token=x+y%3D#preview"
        )

        assertEquals(
            AppDto(
                id = "app/section?id=1&variant=a+b#details",
                name = "Tools & Notes",
                description = "Quoted \"title\" and path C:\\notes",
                category = "Tools/Notes",
                iconUrl = "https://example.com/a%2Fb.png?label=a%20b&token=x+y%3D#preview"
            ),
            mapper.toDto(app)
        )
    }
}
