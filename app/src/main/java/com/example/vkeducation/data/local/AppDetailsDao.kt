package com.example.vkeducation.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class AppDetailsDao {
    @Query("SELECT * FROM app_details WHERE id = :id")
    abstract fun observeById(id: String): Flow<AppDetailsEntity?>

    @Query("SELECT * FROM app_details WHERE id = :id")
    abstract suspend fun getById(id: String): AppDetailsEntity?

    @Upsert
    abstract suspend fun upsert(entity: AppDetailsEntity)

    @Query("UPDATE app_details SET isInWishlist = :isInWishlist WHERE id = :id")
    abstract suspend fun updateWishlistStatus(id: String, isInWishlist: Boolean): Int

    @Transaction
    open suspend fun toggleWishlist(id: String): Int {
        val current = getById(id) ?: return 0
        return updateWishlistStatus(id, !current.isInWishlist)
    }

    @Transaction
    open suspend fun saveRemoteDetails(entity: AppDetailsEntity): AppDetailsEntity {
        val saved = entity.copy(isInWishlist = getById(entity.id)?.isInWishlist ?: false)
        upsert(saved)
        return saved
    }
}
