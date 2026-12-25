package com.example.vkeducation.data

import com.example.vkeducation.data.local.AppDetailsEntityMapper
import com.example.vkeducation.domain.model.AppDetails
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppDetailsRepositoryTest {
    private val dao = FakeAppDetailsDao()
    private val mapper = AppDetailsEntityMapper()

    private val response = AppDetailsDto(
        id = "quicknote",
        name = " QuickNote ",
        developer = "QuickSoft Inc.",
        category = "Производительность",
        ageRating = 12,
        size = 8.25,
        iconUrl = "https://example.com/icon.png",
        screenshotUrlList = listOf(
            "https://example.com/second.png",
            "https://example.com/first.png"
        ),
        description = "Подробное описание café 📚"
    )

    @Test
    fun mapsEveryDetailsFieldAndPreservesScreenshotOrder() = runTest {
        val api = FakeAppsApi(detailsResponse = { response })
        val repository = AppDetailsRepository(api, dao, mapper)

        assertEquals(
            AppDetails(
                name = " QuickNote ",
                developer = "QuickSoft Inc.",
                category = "Производительность",
                ageRating = 12,
                size = 8.25,
                iconUrl = "https://example.com/icon.png",
                screenshots = listOf(
                    "https://example.com/second.png",
                    "https://example.com/first.png"
                ),
                description = "Подробное описание café 📚",
                id = "quicknote"
            ),
            repository.loadAppDetails("quicknote")
        )
        assertEquals(listOf("quicknote"), api.detailsRequests)
        assertEquals(0, api.catalogRequests)
        assertEquals(mapper.fromDto(response), dao.getById("quicknote"))
    }

    @Test
    fun preservesMissingIconAndAnEmptyScreenshotList() = runTest {
        val api = FakeAppsApi(
            detailsResponse = {
                response.copy(iconUrl = null, screenshotUrlList = emptyList())
            }
        )
        val repository = AppDetailsRepository(api, dao, mapper)

        assertEquals(
            AppDetails(
                name = " QuickNote ",
                developer = "QuickSoft Inc.",
                category = "Производительность",
                ageRating = 12,
                size = 8.25,
                iconUrl = null,
                screenshots = emptyList(),
                description = "Подробное описание café 📚",
                id = "quicknote"
            ),
            repository.loadAppDetails("quicknote")
        )
    }

    @Test
    fun forwardsTheExactIdAndRequestsFreshDetailsOnEveryLoad() = runTest {
        val appId = " app/with spaces?version=2 "
        val api = FakeAppsApi(detailsResponse = { response })
        val repository = AppDetailsRepository(api, dao, mapper)

        assertEquals(" QuickNote ", repository.loadAppDetails(appId).name)
        api.detailsResponse = { response.copy(name = "Updated", size = 12.5) }
        val refreshed = repository.loadAppDetails(appId)

        assertEquals("Updated", refreshed.name)
        assertEquals(12.5, refreshed.size, 0.0)
        assertEquals(listOf(appId, appId), api.detailsRequests)
        assertEquals(0, api.catalogRequests)
    }

    @Test
    fun propagatesDetailsFailureWithoutReplacingIt() = runTest {
        val failure = IOException("Details unavailable")
        val api = FakeAppsApi(detailsResponse = { throw failure })
        val repository = AppDetailsRepository(api, dao, mapper)

        val result = runCatching { repository.loadAppDetails("quicknote") }

        assertSame(failure, result.exceptionOrNull())
        assertEquals(listOf("quicknote"), api.detailsRequests)
    }

    @Test
    fun canLoadAnotherAppAfterAnApiFailure() = runTest {
        val failure = IOException("App unavailable")
        val api = FakeAppsApi(detailsResponse = { throw failure })
        val repository = AppDetailsRepository(api, dao, mapper)

        assertSame(
            failure,
            runCatching { repository.loadAppDetails("missing") }.exceptionOrNull()
        )
        api.detailsResponse = { response }

        assertEquals(" QuickNote ", repository.loadAppDetails("quicknote").name)
        assertEquals(listOf("missing", "quicknote"), api.detailsRequests)
    }

    @Test
    fun propagatesDetailsCancellationWithoutRetryingOrReturningData() = runTest {
        val cancellation = CancellationException("Details request cancelled")
        val api = FakeAppsApi(detailsResponse = { throw cancellation })
        val repository = AppDetailsRepository(api, dao, mapper)

        val result = runCatching { repository.loadAppDetails("quicknote") }

        assertSame(cancellation, result.exceptionOrNull())
        assertEquals(listOf("quicknote"), api.detailsRequests)
    }

    @Test
    fun observesSavedDetailsAndWishlistChangesThroughTheDao() = runTest {
        val api = FakeAppsApi(detailsResponse = { response })
        val repository = AppDetailsRepository(api, dao, mapper)
        val observed = mutableListOf<AppDetails>()
        backgroundScope.launch {
            repository.observeAppDetails("quicknote").toList(observed)
        }
        testScheduler.runCurrent()
        assertEquals(emptyList<AppDetails>(), observed)

        val loaded = repository.loadAppDetails("quicknote")
        testScheduler.runCurrent()
        repository.toggleWishlist("quicknote")
        testScheduler.runCurrent()
        repository.toggleWishlist("quicknote")
        testScheduler.runCurrent()

        assertEquals(
            listOf(loaded, loaded.copy(isInWishlist = true), loaded),
            observed
        )
        assertEquals(listOf("quicknote"), api.detailsRequests)
    }

    @Test
    fun refreshUpdatesServerFieldsAndPreservesSavedWishlist() = runTest {
        val api = FakeAppsApi(detailsResponse = { response })
        val repository = AppDetailsRepository(api, dao, mapper)
        repository.loadAppDetails("quicknote")
        repository.toggleWishlist("quicknote")
        api.detailsResponse = { response.copy(name = "Updated", size = 12.5) }

        val refreshed = repository.loadAppDetails("quicknote")

        assertEquals("Updated", refreshed.name)
        assertEquals(12.5, refreshed.size, 0.0)
        assertTrue(refreshed.isInWishlist)
        assertEquals(mapper.toEntity(refreshed), dao.getById("quicknote"))
        assertEquals(refreshed, repository.observeAppDetails("quicknote").first())
    }

    @Test
    fun observingASavedAppDoesNotCallTheServer() = runTest {
        val saved = mapper.fromDto(response).copy(isInWishlist = true)
        dao.upsert(saved)
        val api = FakeAppsApi()
        val repository = AppDetailsRepository(api, dao, mapper)

        assertEquals(mapper.toDomain(saved), repository.observeAppDetails("quicknote").first())
        assertEquals(emptyList<String>(), api.detailsRequests)
    }

    @Test
    fun togglesOnlyTheRequestedApp() = runTest {
        dao.upsert(mapper.fromDto(response))
        dao.upsert(mapper.fromDto(response.copy(id = "another")))
        val api = FakeAppsApi()
        val repository = AppDetailsRepository(api, dao, mapper)

        repository.toggleWishlist("quicknote")

        assertTrue(checkNotNull(dao.getById("quicknote")).isInWishlist)
        assertFalse(checkNotNull(dao.getById("another")).isInWishlist)
        assertEquals(emptyList<String>(), api.detailsRequests)
    }
}
