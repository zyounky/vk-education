package com.example.vkeducation.domain.usecase

import com.example.vkeducation.domain.model.AppDetails
import com.example.vkeducation.domain.repository.FakeDetailsRepository
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test

class LoadAppDetailsUseCaseTest {
    private val app = AppDetails(
        name = "Заметки 📒",
        developer = "QuickSoft",
        category = "Работа",
        ageRating = 3,
        size = 8.2,
        iconUrl = "https://example.com/icon.png",
        screenshots = listOf("https://example.com/2.png", "https://example.com/1.png"),
        description = "Идеи\nСписки"
    )

    @Test
    fun forwardsTheExactIdAndReturnsAllDetails() = runTest {
        val requestedIds = mutableListOf<String>()
        val useCase = LoadAppDetailsUseCase(FakeDetailsRepository { id ->
            requestedIds.add(id)
            app
        })
        val id = "fa2e31b8-1234-4cf7-9914-108a170a1b01"

        assertEquals(app, useCase(id))
        assertEquals(listOf(id), requestedIds)
    }

    @Test
    fun acceptsDetailsWithNoMedia() = runTest {
        val withoutMedia = app.copy(iconUrl = null, screenshots = emptyList())
        val useCase = LoadAppDetailsUseCase(FakeDetailsRepository { withoutMedia })

        assertEquals(withoutMedia, useCase("notes"))
    }

    @Test
    fun loadsEachRequestedAppWithoutReusingPreviousDetails() = runTest {
        val ids = mutableListOf<String>()
        val useCase = LoadAppDetailsUseCase(FakeDetailsRepository { id ->
            ids.add(id)
            app.copy(name = id)
        })

        assertEquals(app.copy(name = "first"), useCase("first"))
        assertEquals(app.copy(name = "second"), useCase("second"))
        assertEquals(listOf("first", "second"), ids)
    }

    @Test
    fun propagatesTheRepositoryFailure() = runTest {
        val failure = IOException("Unavailable")
        val useCase = LoadAppDetailsUseCase(FakeDetailsRepository { throw failure })

        try {
            useCase("notes")
            fail("The repository failure should reach the caller")
        } catch (actual: IOException) {
            assertSame(failure, actual)
        }
    }

    @Test
    fun retriesTheRequestedIdAfterAFailedCall() = runTest {
        val ids = mutableListOf<String>()
        val useCase = LoadAppDetailsUseCase(FakeDetailsRepository { id ->
            ids.add(id)
            if (ids.size == 1) throw IOException("Offline")
            app
        })

        try {
            useCase("notes")
            fail("The first call should fail")
        } catch (_: IOException) {
            // The same use case remains available for an explicit retry.
        }

        assertEquals(app, useCase("notes"))
        assertEquals(listOf("notes", "notes"), ids)
    }

    @Test
    fun cancellingTheCallerCancelsTheSuspendedDetailsRequest() = runTest {
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        val useCase = LoadAppDetailsUseCase(FakeDetailsRepository {
            started.complete(Unit)
            try {
                awaitCancellation()
            } finally {
                cancelled.complete(Unit)
            }
        })
        val job = launch { useCase("notes") }

        started.await()
        job.cancel()
        job.join()

        assertEquals(true, job.isCancelled)
        assertEquals(true, cancelled.isCompleted)
    }
}
