package com.example.vkeducation.domain.repository

import com.example.vkeducation.domain.model.AppDetails

fun interface DetailsRepository {
    suspend fun loadAppDetails(id: String): AppDetails
}
