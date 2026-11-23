package com.example.vkeducation.data

import com.example.vkeducation.domain.model.AppDetails
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class AppDetailsRepositoryTest {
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
        val repository = AppDetailsRepository(api)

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
                description = "Подробное описание café 📚"
            ),
            repository.loadAppDetails("quicknote")
        )
        assertEquals(listOf("quicknote"), api.detailsRequests)
        assertEquals(0, api.catalogRequests)
    }

    @Test
    fun preservesMissingIconAndAnEmptyScreenshotList() = runTest {
        val api = FakeAppsApi(
            detailsResponse = {
                response.copy(iconUrl = null, screenshotUrlList = emptyList())
            }
        )
        val repository = AppDetailsRepository(api)

        assertEquals(
            AppDetails(
                name = " QuickNote ",
                developer = "QuickSoft Inc.",
                category = "Производительность",
                ageRating = 12,
                size = 8.25,
                iconUrl = null,
                screenshots = emptyList(),
                description = "Подробное описание café 📚"
            ),
            repository.loadAppDetails("quicknote")
        )
    }

    @Test
    fun forwardsTheExactIdAndRequestsFreshDetailsOnEveryLoad() = runTest {
        val appId = " app/with spaces?version=2 "
        val api = FakeAppsApi(detailsResponse = { response })
        val repository = AppDetailsRepository(api)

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
        val repository = AppDetailsRepository(api)

        val result = runCatching { repository.loadAppDetails("quicknote") }

        assertSame(failure, result.exceptionOrNull())
        assertEquals(listOf("quicknote"), api.detailsRequests)
    }

    @Test
    fun canLoadAnotherAppAfterAnApiFailure() = runTest {
        val failure = IOException("App unavailable")
        val api = FakeAppsApi(detailsResponse = { throw failure })
        val repository = AppDetailsRepository(api)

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
        val repository = AppDetailsRepository(api)

        val result = runCatching { repository.loadAppDetails("quicknote") }

        assertSame(cancellation, result.exceptionOrNull())
        assertEquals(listOf("quicknote"), api.detailsRequests)
    }
}
