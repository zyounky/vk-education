package com.example.vkeducation.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RatingsRepositoryTest {
    private val repository = RatingsRepository(SimulatedRatingsApi())
    private val appIds = listOf("first", "second", "third")
    private val expectedRatings = mapOf("first" to 4.2f, "second" to 3.2f, "third" to 4.1f)

    @Test
    fun sequentialLoadWaitsForEveryRatingAndPreservesIdsAndOrder() = runTest {
        val pending = async { repository.loadSequentially(appIds) }
        runCurrent()

        advanceTimeBy(4_499)
        runCurrent()
        assertFalse(pending.isCompleted)

        advanceTimeBy(1)
        runCurrent()
        val result = pending.await()

        assertEquals(4_500L, testScheduler.currentTime)
        assertEquals(expectedRatings, result.byAppId)
        assertEquals(appIds, result.byAppId.keys.toList())
    }

    @Test
    fun parallelLoadCompletesAllRatingsAfterASingleRequestDelay() = runTest {
        val pending = async { repository.loadInParallel(appIds) }
        runCurrent()

        advanceTimeBy(1_499)
        runCurrent()
        assertFalse(pending.isCompleted)

        advanceTimeBy(1)
        runCurrent()
        val result = pending.await()

        assertEquals(1_500L, testScheduler.currentTime)
        assertEquals(expectedRatings, result.byAppId)
        assertEquals(appIds, result.byAppId.keys.toList())
    }

    @Test
    fun emptySequentialLoadReturnsAnEmptyMapWithoutWaitingForTheApi() = runTest {
        val result = repository.loadSequentially(emptyList())

        assertTrue(result.byAppId.isEmpty())
        assertEquals(0L, testScheduler.currentTime)
    }

    @Test
    fun emptyParallelLoadReturnsAnEmptyMapWithoutWaitingForTheApi() = runTest {
        val result = repository.loadInParallel(emptyList())

        assertTrue(result.byAppId.isEmpty())
        assertEquals(0L, testScheduler.currentTime)
    }

    @Test
    fun parentCancellationStopsSequentialLoadBeforeItPublishesPartialRatings() = runTest {
        var published: MeasuredRatings? = null
        val parent = launch { published = repository.loadSequentially(appIds) }
        runCurrent()
        advanceTimeBy(2_000)
        runCurrent()
        assertFalse(parent.isCompleted)

        parent.cancelAndJoin()
        advanceUntilIdle()

        assertTrue(parent.isCancelled)
        assertNull(published)
        assertFalse(parent.children.any())
    }

    @Test
    fun parentCancellationStopsParallelLoadAndItsChildRequests() = runTest {
        var published: MeasuredRatings? = null
        val parent = launch { published = repository.loadInParallel(appIds) }
        runCurrent()
        advanceTimeBy(750)
        runCurrent()
        assertFalse(parent.isCompleted)
        assertTrue(parent.children.any())

        parent.cancelAndJoin()
        advanceUntilIdle()

        assertTrue(parent.isCancelled)
        assertNull(published)
        assertFalse(parent.children.any())
    }
}
