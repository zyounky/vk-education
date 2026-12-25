package com.example.vkeducation.domain.usecase

import com.example.vkeducation.domain.model.AppDetails
import com.example.vkeducation.domain.repository.DetailsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveAppDetailsUseCase @Inject constructor(private val repository: DetailsRepository) {
    operator fun invoke(id: String): Flow<AppDetails> = repository.observeAppDetails(id)
}
