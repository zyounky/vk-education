package com.example.vkeducation.domain.usecase

import com.example.vkeducation.domain.repository.DetailsRepository
import javax.inject.Inject

class ToggleWishlistUseCase @Inject constructor(private val repository: DetailsRepository) {
    suspend operator fun invoke(id: String) = repository.toggleWishlist(id)
}
