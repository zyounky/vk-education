package com.example.vkeducation.domain.usecase

import com.example.vkeducation.domain.model.AppDetails
import com.example.vkeducation.domain.repository.DetailsRepository
import javax.inject.Inject

class LoadAppDetailsUseCase @Inject constructor(private val repository: DetailsRepository) {
    suspend operator fun invoke(id: String): AppDetails = repository.loadAppDetails(id)
}
