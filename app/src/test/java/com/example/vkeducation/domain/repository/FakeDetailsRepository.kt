package com.example.vkeducation.domain.repository

import com.example.vkeducation.domain.model.AppDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update

internal class FakeDetailsRepository(
    private val loadResponse: suspend (String) -> AppDetails
) : DetailsRepository {
    val updates = MutableStateFlow<AppDetails?>(null)
    val observedIds = mutableListOf<String>()
    val toggledIds = mutableListOf<String>()
    var toggleAction: suspend (String) -> Unit = {
        updates.update { app -> app?.copy(isInWishlist = !app.isInWishlist) }
    }

    override suspend fun loadAppDetails(id: String): AppDetails {
        val result = loadResponse(id)
        updates.value = result
        return result
    }

    override fun observeAppDetails(id: String): Flow<AppDetails> {
        observedIds.add(id)
        return updates.filterNotNull()
    }

    override suspend fun toggleWishlist(id: String) {
        toggledIds.add(id)
        toggleAction(id)
    }
}
