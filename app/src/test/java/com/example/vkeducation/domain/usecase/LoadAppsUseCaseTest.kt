package com.example.vkeducation.domain.usecase

import com.example.vkeducation.domain.model.AppInfo
import com.example.vkeducation.domain.repository.AppsRepository
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test

class LoadAppsUseCaseTest {
    private val firstApp = AppInfo(
        id = "notes",
        name = " Заметки 📒 ",
        description = "Списки\nИдеи",
        category = "Работа",
        iconUrl = null
    )

    @Test
    fun returnsTheCatalogWithoutReorderingOrRemovingDuplicateNames() = runTest {
        val apps = listOf(firstApp, firstApp.copy(id = "second"), firstApp.copy(id = "third"))
        val useCase = LoadAppsUseCase(AppsRepository { apps })

        assertEquals(apps, useCase())
    }

    @Test
    fun returnsAnEmptyCatalog() = runTest {
        val useCase = LoadAppsUseCase(AppsRepository { emptyList() })

        assertEquals(emptyList<AppInfo>(), useCase())
    }

    @Test
    fun loadsFreshContentOnEachInvocation() = runTest {
        var loads = 0
        val useCase = LoadAppsUseCase(AppsRepository {
            loads++
            listOf(firstApp.copy(description = "Revision $loads"))
        })

        assertEquals(listOf(firstApp.copy(description = "Revision 1")), useCase())
        assertEquals(listOf(firstApp.copy(description = "Revision 2")), useCase())
        assertEquals(2, loads)
    }

    @Test
    fun propagatesTheRepositoryFailure() = runTest {
        val failure = IOException("Offline")
        val useCase = LoadAppsUseCase(AppsRepository { throw failure })

        try {
            useCase()
            fail("The repository failure should reach the caller")
        } catch (actual: IOException) {
            assertSame(failure, actual)
        }
    }

    @Test
    fun canBeCalledAgainAfterAFailure() = runTest {
        var available = false
        val useCase = LoadAppsUseCase(AppsRepository {
            if (!available) throw IOException("Offline")
            listOf(firstApp)
        })

        try {
            useCase()
            fail("The first call should fail")
        } catch (_: IOException) {
            available = true
        }

        assertEquals(listOf(firstApp), useCase())
    }

    @Test
    fun cancellingTheCallerCancelsTheSuspendedRepositoryOperation() = runTest {
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        val useCase = LoadAppsUseCase(AppsRepository {
            started.complete(Unit)
            try {
                awaitCancellation()
            } finally {
                cancelled.complete(Unit)
            }
        })
        val job = launch { useCase() }

        started.await()
        job.cancel()
        job.join()

        assertEquals(true, job.isCancelled)
        assertEquals(true, cancelled.isCompleted)
    }
}
