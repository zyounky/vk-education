package com.example.vkeducation.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDetailsDatabaseTest {
    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private val databaseName = "wishlist-test-${UUID.randomUUID()}.db"
    private val details = AppDetailsEntity(
        id = "notes",
        name = "Заметки 📒",
        developer = "QuickSoft",
        category = "Работа",
        ageRating = 3,
        size = 8.25,
        iconUrl = null,
        screenshots = listOf("https://example.com/2.png", "https://example.com/1.png?title=café"),
        description = "Списки\nИдеи"
    )

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        database = openDatabase()
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun observingDetailsEmitsTheInitialRowAndBothWishlistChanges() = runBlocking {
        val dao = database.appDetailsDao()
        val updates = Channel<AppDetailsEntity?>(Channel.UNLIMITED)
        val observer = launch(Dispatchers.IO) {
            dao.observeById(details.id).distinctUntilChanged().collect { updates.send(it) }
        }
        try {
            assertNull(withTimeout(5_000) { updates.receive() })

            dao.saveRemoteDetails(details)
            assertEquals(details, withTimeout(5_000) { updates.receive() })

            assertEquals(1, dao.toggleWishlist(details.id))
            assertEquals(
                details.copy(isInWishlist = true),
                withTimeout(5_000) { updates.receive() }
            )

            assertEquals(1, dao.toggleWishlist(details.id))
            assertEquals(details, withTimeout(5_000) { updates.receive() })
        } finally {
            observer.cancelAndJoin()
            updates.close()
        }
    }

    @Test
    fun wishlistAndCachedDetailsPersistWhenTheDatabaseIsReopened() = runBlocking {
        database.appDetailsDao().saveRemoteDetails(details)
        database.appDetailsDao().toggleWishlist(details.id)
        database.close()

        database = openDatabase()
        assertEquals(details.copy(isInWishlist = true), database.appDetailsDao().getById(details.id))
        assertTrue(withTimeout(5_000) {
            database.appDetailsDao().observeById(details.id).first()!!.isInWishlist
        })

        database.appDetailsDao().toggleWishlist(details.id)
        database.close()
        database = openDatabase()

        assertEquals(details, database.appDetailsDao().getById(details.id))
    }

    @Test
    fun refreshingDetailsPreservesTheStoredWishlistChoice() = runBlocking {
        val dao = database.appDetailsDao()
        dao.saveRemoteDetails(details)
        dao.toggleWishlist(details.id)
        val remoteUpdate = details.copy(name = "Updated", screenshots = emptyList())

        val saved = dao.saveRemoteDetails(remoteUpdate)

        assertEquals(remoteUpdate.copy(isInWishlist = true), saved)
        assertEquals(saved, dao.getById(details.id))
        assertTrue(dao.getById(details.id)!!.isInWishlist)
    }

    @Test
    fun updatingWishlistStatusAffectsOnlyTheRequestedRow() = runBlocking {
        val dao = database.appDetailsDao()
        val otherDetails = details.copy(id = "other-app")
        dao.upsert(details)
        dao.upsert(otherDetails)

        assertEquals(1, dao.updateWishlistStatus(details.id, true))

        assertEquals(details.copy(isInWishlist = true), dao.getById(details.id))
        assertEquals(otherDetails, dao.getById(otherDetails.id))
        assertEquals(0, dao.updateWishlistStatus("missing-app", true))
        assertNull(dao.getById("missing-app"))
    }

    @Test
    fun concurrentRefreshAndToggleRetainUpdatedContentAndTheWishlistChoice() = runBlocking {
        val dao = database.appDetailsDao()
        repeat(10) { revision ->
            dao.upsert(details)
            val remoteUpdate = details.copy(name = "Revision $revision")

            coroutineScope {
                launch(Dispatchers.IO) { dao.saveRemoteDetails(remoteUpdate) }
                launch(Dispatchers.IO) { assertEquals(1, dao.toggleWishlist(details.id)) }
            }

            assertEquals(remoteUpdate.copy(isInWishlist = true), dao.getById(details.id))
        }
    }

    @Test
    fun twoConcurrentWishlistTogglesRestoreTheOriginalChoice() = runBlocking {
        val dao = database.appDetailsDao()
        dao.saveRemoteDetails(details)

        coroutineScope {
            launch(Dispatchers.IO) { assertEquals(1, dao.toggleWishlist(details.id)) }
            launch(Dispatchers.IO) { assertEquals(1, dao.toggleWishlist(details.id)) }
        }

        val stored = dao.getById(details.id)
        assertEquals(details, stored)
        assertFalse(stored!!.isInWishlist)
    }

    private fun openDatabase(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, databaseName).build()
}
