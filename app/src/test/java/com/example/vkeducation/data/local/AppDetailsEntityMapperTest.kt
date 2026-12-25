package com.example.vkeducation.data.local

import com.example.vkeducation.data.AppDetailsDto
import com.example.vkeducation.domain.model.AppDetails
import org.junit.Assert.assertEquals
import org.junit.Test

class AppDetailsEntityMapperTest {
    private val mapper = AppDetailsEntityMapper()
    private val entity = AppDetailsEntity(
        id = "app-id",
        name = " QuickNote ",
        developer = "Разработчик",
        category = "Работа",
        ageRating = 12,
        size = 8.25,
        iconUrl = "https://example.com/icon.png?version=2",
        screenshots = listOf("https://example.com/second.png", "https://example.com/first.png"),
        description = "Описание café 📚",
        isInWishlist = true
    )
    private val details = AppDetails(
        name = " QuickNote ",
        developer = "Разработчик",
        category = "Работа",
        ageRating = 12,
        size = 8.25,
        iconUrl = "https://example.com/icon.png?version=2",
        screenshots = listOf("https://example.com/second.png", "https://example.com/first.png"),
        description = "Описание café 📚",
        id = "app-id",
        isInWishlist = true
    )

    @Test
    fun mapsAllEntityFieldsIncludingIdWishlistAndScreenshotOrder() {
        assertEquals(details, mapper.toDomain(entity))
    }

    @Test
    fun mapsAllDomainFieldsBackToTheEntity() {
        assertEquals(entity, mapper.toEntity(details))
    }

    @Test
    fun roundTripsBothWishlistValuesAndOptionalMedia() {
        listOf(false, true).forEach { inWishlist ->
            val stored = entity.copy(
                isInWishlist = inWishlist,
                iconUrl = null,
                screenshots = emptyList()
            )
            val model = details.copy(
                isInWishlist = inWishlist,
                iconUrl = null,
                screenshots = emptyList()
            )

            assertEquals(stored, mapper.toEntity(mapper.toDomain(stored)))
            assertEquals(model, mapper.toDomain(mapper.toEntity(model)))
        }
    }

    @Test
    fun mapsRemoteDetailsIntoANewEntityWithWishlistDisabled() {
        val dto = AppDetailsDto(
            id = "app-id",
            name = " QuickNote ",
            developer = "Разработчик",
            category = "Работа",
            ageRating = 12,
            size = 8.25,
            iconUrl = "https://example.com/icon.png?version=2",
            screenshotUrlList = listOf(
                "https://example.com/second.png",
                "https://example.com/first.png"
            ),
            description = "Описание café 📚"
        )

        assertEquals(entity.copy(isInWishlist = false), mapper.fromDto(dto))
    }
}
