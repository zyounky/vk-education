package com.example.vkeducation.data

import com.example.vkeducation.domain.model.AppInfo
import java.io.IOException
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class RemoteAppsRepositoryTest {
    private val requests = ConcurrentLinkedQueue<Request>()

    @Test
    fun mapsEveryCatalogFieldWithoutChangingOrderOrMergingDuplicateNames() = runTest {
        val api = FakeAppsApi(
            catalogResponse = {
                listOf(
                    AppDto("second", " Заметки ", "Описание café 📚", "Работа", "https://example.com/notes.png"),
                    AppDto("first", " Заметки ", "Другое описание", "", null)
                )
            }
        )
        val repository = RemoteAppsRepository(api, AppMapper())

        assertEquals(
            listOf(
                AppInfo("second", " Заметки ", "Описание café 📚", "Работа", "https://example.com/notes.png"),
                AppInfo("first", " Заметки ", "Другое описание", "", null)
            ),
            repository.loadApps()
        )
        assertEquals(1, api.catalogRequests)
        assertEquals(emptyList<String>(), api.detailsRequests)
    }

    @Test
    fun returnsAnEmptyCatalogWithoutRequestingAppDetails() = runTest {
        val api = FakeAppsApi(catalogResponse = { emptyList() })
        val repository = RemoteAppsRepository(api, AppMapper())

        assertEquals(emptyList<AppInfo>(), repository.loadApps())
        assertEquals(1, api.catalogRequests)
        assertEquals(emptyList<String>(), api.detailsRequests)
    }

    @Test
    fun readsUpdatedServerDataOnEveryLoad() = runTest {
        val original = AppDto("app", "Original", "First description", "Work", null)
        val updated = original.copy(name = "Updated", iconUrl = "https://example.com/new.png")
        val api = FakeAppsApi(catalogResponse = { listOf(original) })
        val repository = RemoteAppsRepository(api, AppMapper())

        assertEquals(
            listOf(AppInfo("app", "Original", "First description", "Work")),
            repository.loadApps()
        )
        api.catalogResponse = { listOf(updated) }
        assertEquals(
            listOf(AppInfo("app", "Updated", "First description", "Work", "https://example.com/new.png")),
            repository.loadApps()
        )
        assertEquals(2, api.catalogRequests)
    }

    @Test
    fun propagatesCatalogFailureWithoutReplacingIt() = runTest {
        val failure = IOException("Catalog unavailable")
        val api = FakeAppsApi(catalogResponse = { throw failure })
        val repository = RemoteAppsRepository(api, AppMapper())

        val result = runCatching { repository.loadApps() }

        assertSame(failure, result.exceptionOrNull())
        assertEquals(1, api.catalogRequests)
    }

    @Test
    fun canLoadAgainAfterAnApiFailure() = runTest {
        val failure = IOException("Offline")
        val api = FakeAppsApi(catalogResponse = { throw failure })
        val repository = RemoteAppsRepository(api, AppMapper())

        assertSame(failure, runCatching { repository.loadApps() }.exceptionOrNull())
        api.catalogResponse = {
            listOf(AppDto("recovered", "Recovered", "Available again", "Work", null))
        }

        assertEquals(
            listOf(AppInfo("recovered", "Recovered", "Available again", "Work")),
            repository.loadApps()
        )
        assertEquals(2, api.catalogRequests)
    }

    @Test
    fun propagatesCatalogCancellationWithoutRetryingOrReturningData() = runTest {
        val cancellation = CancellationException("Catalog request cancelled")
        val api = FakeAppsApi(catalogResponse = { throw cancellation })
        val repository = RemoteAppsRepository(api, AppMapper())

        val result = runCatching { repository.loadApps() }

        assertSame(cancellation, result.exceptionOrNull())
        assertEquals(1, api.catalogRequests)
    }

    @Test
    fun readsCurrentCatalogAndPreservesIdsDisplayFieldsAndSourceOrder() = runTest {
        val api = createApi(
            """
            [
                {
                    "id": "first",
                    "name": " Заметки ",
                    "description": "Описание: café",
                    "category": "Работа",
                    "iconUrl": "https://example.com/notes.png"
                },
                {
                    "id": "second",
                    "name": " Заметки ",
                    "description": "Другие заметки",
                    "category": ""
                }
            ]
            """.trimIndent(),
            "[]"
        )
        val repository = RemoteAppsRepository(api, AppMapper())

        assertEquals(
            listOf(
                AppInfo(
                    id = "first",
                    name = " Заметки ",
                    description = "Описание: café",
                    category = "Работа",
                    iconUrl = "https://example.com/notes.png"
                ),
                AppInfo(
                    id = "second",
                    name = " Заметки ",
                    description = "Другие заметки",
                    category = ""
                )
            ),
            repository.loadApps()
        )
        assertEquals(emptyList<AppInfo>(), repository.loadApps())
        assertEquals(listOf("GET", "GET"), requests.map { it.method })
        assertEquals(listOf("/catalog", "/catalog"), requests.map { it.url.encodedPath })
    }

    @Test
    fun requestsAppDetailsByIdAndDeserializesTheResponse() = runTest {
        val appId = "fa2e31b8-1234-4cf7-9914-108a170a1b01"
        val api = createApi(
            """
            {
                "id": "$appId",
                "name": "QuickNote",
                "developer": "QuickSoft Inc.",
                "category": "Производительность",
                "ageRating": 3,
                "size": 8.2,
                "iconUrl": "https://example.com/icon.png",
                "screenshotUrlList": ["https://example.com/screen.png"],
                "description": "Подробное описание"
            }
            """.trimIndent()
        )

        assertEquals(
            AppDetailsDto(
                id = appId,
                name = "QuickNote",
                developer = "QuickSoft Inc.",
                category = "Производительность",
                ageRating = 3,
                size = 8.2,
                iconUrl = "https://example.com/icon.png",
                screenshotUrlList = listOf("https://example.com/screen.png"),
                description = "Подробное описание"
            ),
            api.getAppDetails(appId)
        )
        val request = requests.single()
        assertEquals("GET", request.method)
        assertEquals("/catalog/$appId", request.url.encodedPath)
    }

    private fun createApi(vararg responses: String): AppsApi {
        val bodies = ConcurrentLinkedQueue(responses.toList())
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                requests.add(request)
                val body = bodies.poll() ?: throw IOException("No response queued for ${request.url}")
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
        return Retrofit.Builder()
            .baseUrl("https://example.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AppsApi::class.java)
    }
}
