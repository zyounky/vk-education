package com.example.vkeducation.data

import com.example.vkeducation.data.local.AppDetailsDao
import com.example.vkeducation.data.local.AppDetailsEntityMapper
import com.example.vkeducation.domain.model.AppDetails
import com.example.vkeducation.domain.repository.DetailsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map

class AppDetailsRepository @Inject constructor(
    private val api: AppsApi,
    private val dao: AppDetailsDao,
    private val mapper: AppDetailsEntityMapper
) : DetailsRepository {
    override suspend fun loadAppDetails(id: String): AppDetails {
        val dto = api.getAppDetails(id)
        val saved = dao.saveRemoteDetails(mapper.fromDto(dto))
        return mapper.toDomain(saved)
    }

    override fun observeAppDetails(id: String): Flow<AppDetails> =
        dao.observeById(id).filterNotNull().map(mapper::toDomain)

    override suspend fun toggleWishlist(id: String) {
        dao.toggleWishlist(id)
    }
}
