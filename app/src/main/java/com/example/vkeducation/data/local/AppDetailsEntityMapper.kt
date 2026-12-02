package com.example.vkeducation.data.local

import com.example.vkeducation.data.AppDetailsDto
import com.example.vkeducation.domain.model.AppDetails
import javax.inject.Inject

class AppDetailsEntityMapper @Inject constructor() {
    fun toDomain(entity: AppDetailsEntity): AppDetails = AppDetails(
        name = entity.name,
        developer = entity.developer,
        category = entity.category,
        ageRating = entity.ageRating,
        size = entity.size,
        iconUrl = entity.iconUrl,
        screenshots = entity.screenshots,
        description = entity.description,
        id = entity.id,
        isInWishlist = entity.isInWishlist
    )

    fun toEntity(details: AppDetails): AppDetailsEntity = AppDetailsEntity(
        id = details.id,
        name = details.name,
        developer = details.developer,
        category = details.category,
        ageRating = details.ageRating,
        size = details.size,
        iconUrl = details.iconUrl,
        screenshots = details.screenshots,
        description = details.description,
        isInWishlist = details.isInWishlist
    )

    fun fromDto(dto: AppDetailsDto): AppDetailsEntity = AppDetailsEntity(
        id = dto.id,
        name = dto.name,
        developer = dto.developer,
        category = dto.category,
        ageRating = dto.ageRating,
        size = dto.size,
        iconUrl = dto.iconUrl,
        screenshots = dto.screenshotUrlList,
        description = dto.description
    )
}
