package com.example.vkeducation.data

import com.example.vkeducation.data.local.AppDetailsDao
import com.example.vkeducation.data.local.AppDetailsEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal class FakeAppDetailsDao : AppDetailsDao() {
    private val rows = MutableStateFlow<Map<String, AppDetailsEntity>>(emptyMap())

    override fun observeById(id: String): Flow<AppDetailsEntity?> =
        rows.map { it[id] }.distinctUntilChanged()

    override suspend fun getById(id: String): AppDetailsEntity? = rows.value[id]

    override suspend fun upsert(entity: AppDetailsEntity) {
        rows.update { it + (entity.id to entity) }
    }

    override suspend fun updateWishlistStatus(id: String, isInWishlist: Boolean): Int {
        if (rows.value[id] == null) return 0
        rows.update { records ->
            val current = checkNotNull(records[id])
            records + (id to current.copy(isInWishlist = isInWishlist))
        }
        return 1
    }
}
