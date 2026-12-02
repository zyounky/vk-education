package com.example.vkeducation.domain.repository

import com.example.vkeducation.domain.model.AppDetails
import kotlinx.coroutines.flow.Flow

interface DetailsRepository {
    suspend fun loadAppDetails(id: String): AppDetails
    fun observeAppDetails(id: String): Flow<AppDetails>
    suspend fun toggleWishlist(id: String)
}
