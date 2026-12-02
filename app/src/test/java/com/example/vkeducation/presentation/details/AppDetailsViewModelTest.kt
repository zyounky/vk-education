package com.example.vkeducation.presentation.details

import androidx.lifecycle.SavedStateHandle
import com.example.vkeducation.domain.model.AppDetails
import com.example.vkeducation.domain.repository.DetailsRepository
import com.example.vkeducation.domain.repository.FakeDetailsRepository
import com.example.vkeducation.domain.usecase.LoadAppDetailsUseCase
import com.example.vkeducation.domain.usecase.ObserveAppDetailsUseCase
import com.example.vkeducation.domain.usecase.ToggleWishlistUseCase
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppDetailsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val app = AppDetails(
        name = "QuickNote",
        developer = "QuickSoft",
        category = "Notes",
        ageRating = 3,
        size = 8.2,
        iconUrl = null,
        screenshots = emptyList(),
        description = "Notes and lists",
        id = "quicknote"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun cancellingMidInstallStopsProgressAndAllowsRestart() = runTest(dispatcher) {
        val viewModel = createViewModel()
        runCurrent()
        viewModel.onInstallClick()
        assertEquals(InstallState.Installing(0), viewModel.content.installState)
        advanceTimeBy(450)
        runCurrent()
        assertEquals(InstallState.Installing(15), viewModel.content.installState)

        viewModel.onInstallClick()
        advanceTimeBy(3_000)
        runCurrent()
        assertEquals(InstallState.NotInstalled, viewModel.content.installState)

        viewModel.onInstallClick()
        advanceTimeBy(3_000)
        runCurrent()
        assertEquals(InstallState.Installed, viewModel.content.installState)
        viewModel.onInstallClick()
        assertEquals(InstallState.Installed, viewModel.content.installState)
    }

    @Test
    fun immediateCancelAndRestartUsesTheNewInstallJob() = runTest(dispatcher) {
        val viewModel = createViewModel()
        viewModel.onInstallClick()
        assertEquals(AppDetailsState.Loading, viewModel.state.value)
        runCurrent()
        viewModel.onInstallClick()
        viewModel.onInstallClick()
        viewModel.onInstallClick()
        advanceTimeBy(150)
        runCurrent()
        assertEquals(InstallState.Installing(5), viewModel.content.installState)
        advanceTimeBy(2_850)
        runCurrent()
        assertEquals(InstallState.Installed, viewModel.content.installState)
    }

    @Test
    fun failedDetailsLoadCanBeRetriedWithoutDuplicateRequests() = runTest(dispatcher) {
        val requestedIds = mutableListOf<String>()
        val repository = FakeDetailsRepository { id ->
            requestedIds.add(id)
            if (requestedIds.size == 1) throw IOException("Offline")
            app
        }
        val viewModel = createViewModel(repository)
        runCurrent()
        assertEquals(AppDetailsState.Error, viewModel.state.value)

        viewModel.retry()
        viewModel.retry()
        assertEquals(AppDetailsState.Loading, viewModel.state.value)
        runCurrent()

        assertEquals(AppDetailsState.Content(app), viewModel.state.value)
        assertEquals(listOf("quicknote", "quicknote"), requestedIds)
    }

    @Test
    fun wishlistChangesArriveThroughTheSubscriptionAndPreserveInstallProgress() = runTest(dispatcher) {
        val repository = FakeDetailsRepository { app }
        val viewModel = createViewModel(repository)
        runCurrent()
        assertEquals(listOf("quicknote"), repository.observedIds)
        viewModel.onInstallClick()
        advanceTimeBy(450)
        runCurrent()

        viewModel.toggleWishlist()
        runCurrent()
        assertTrue(viewModel.content.isInWishlist)
        assertEquals(InstallState.Installing(15), viewModel.content.installState)
        assertEquals(listOf("quicknote"), repository.toggledIds)

        advanceTimeBy(2_550)
        runCurrent()
        assertEquals(InstallState.Installed, viewModel.content.installState)
        viewModel.toggleWishlist()
        runCurrent()
        assertFalse(viewModel.content.isInWishlist)
        assertEquals(InstallState.Installed, viewModel.content.installState)
    }

    @Test
    fun wishlistIconWaitsForTheDatabaseEmission() = runTest(dispatcher) {
        val repository = FakeDetailsRepository { app }
        repository.toggleAction = { }
        val viewModel = createViewModel(repository)
        runCurrent()

        viewModel.toggleWishlist()
        runCurrent()
        assertFalse(viewModel.content.isInWishlist)

        repository.updates.value = app.copy(isInWishlist = true)
        runCurrent()
        assertTrue(viewModel.content.isInWishlist)
    }

    @Test
    fun writeFailureRetainsContentAndAllowsAnotherToggle() = runTest(dispatcher) {
        val repository = FakeDetailsRepository { app }
        repository.toggleAction = { throw IOException("Storage unavailable") }
        val viewModel = createViewModel(repository)
        runCurrent()
        viewModel.toggleWishlist()
        runCurrent()

        assertEquals(app, viewModel.content.app)
        assertTrue(viewModel.content.wishlistError)
        repository.toggleAction = { repository.updates.value = app.copy(isInWishlist = true) }
        viewModel.toggleWishlist()
        runCurrent()

        assertTrue(viewModel.content.isInWishlist)
        assertFalse(viewModel.content.wishlistError)
    }

    @Test
    fun networkFailureKeepsCachedWishlistContentVisible() = runTest(dispatcher) {
        val failRefresh = CompletableDeferred<Unit>()
        val repository = FakeDetailsRepository {
            failRefresh.await()
            throw IOException("Offline")
        }
        repository.updates.value = app.copy(isInWishlist = true)
        val viewModel = createViewModel(repository)
        runCurrent()
        assertTrue(viewModel.content.isInWishlist)

        failRefresh.complete(Unit)
        runCurrent()
        assertEquals(AppDetailsState.Content(app.copy(isInWishlist = true)), viewModel.state.value)
    }

    @Test
    fun subscriptionFailureShowsTheErrorState() = runTest(dispatcher) {
        val repository = object : DetailsRepository {
            override suspend fun loadAppDetails(id: String): AppDetails = app
            override fun observeAppDetails(id: String) = flow<AppDetails> {
                throw IOException("Database unavailable")
            }
            override suspend fun toggleWishlist(id: String) = Unit
        }
        val viewModel = createViewModel(repository)
        runCurrent()

        assertEquals(AppDetailsState.Error, viewModel.state.value)
    }

    @Test
    fun retryCancelsThePreviousFetchAfterASubscriptionFailure() = runTest(dispatcher) {
        val updates = MutableSharedFlow<AppDetails>(replay = 1)
        val cancelled = CompletableDeferred<Unit>()
        var loads = 0
        var observations = 0
        val repository = object : DetailsRepository {
            override suspend fun loadAppDetails(id: String): AppDetails {
                loads++
                if (loads == 1) {
                    try {
                        awaitCancellation()
                    } finally {
                        cancelled.complete(Unit)
                    }
                }
                updates.emit(app)
                return app
            }

            override fun observeAppDetails(id: String) = flow {
                observations++
                if (observations == 1) throw IOException("Database unavailable")
                updates.collect { emit(it) }
            }

            override suspend fun toggleWishlist(id: String) = Unit
        }
        val viewModel = createViewModel(repository)
        runCurrent()
        assertEquals(AppDetailsState.Error, viewModel.state.value)

        viewModel.retry()
        runCurrent()

        assertTrue(cancelled.isCompleted)
        assertEquals(2, loads)
        assertEquals(AppDetailsState.Content(app), viewModel.state.value)
    }

    @Test
    fun subscriptionFailureCancelsInstallationBeforeRetry() = runTest(dispatcher) {
        val failSubscription = CompletableDeferred<Unit>()
        var observations = 0
        val repository = object : DetailsRepository {
            override suspend fun loadAppDetails(id: String): AppDetails = app
            override fun observeAppDetails(id: String) = flow {
                observations++
                emit(app)
                if (observations == 1) {
                    failSubscription.await()
                    throw IOException("Database unavailable")
                }
                awaitCancellation()
            }
            override suspend fun toggleWishlist(id: String) = Unit
        }
        val viewModel = createViewModel(repository)
        runCurrent()
        viewModel.onInstallClick()
        advanceTimeBy(450)
        runCurrent()
        assertEquals(InstallState.Installing(15), viewModel.content.installState)

        failSubscription.complete(Unit)
        runCurrent()
        assertEquals(AppDetailsState.Error, viewModel.state.value)
        viewModel.retry()
        runCurrent()
        advanceTimeBy(3_000)
        runCurrent()

        assertEquals(InstallState.NotInstalled, viewModel.content.installState)
    }

    private fun createViewModel(repository: DetailsRepository = FakeDetailsRepository { app }) =
        AppDetailsViewModel(
            savedStateHandle = SavedStateHandle(mapOf(APP_ID_ARGUMENT to "quicknote")),
            loadAppDetailsUseCase = LoadAppDetailsUseCase(repository),
            observeAppDetailsUseCase = ObserveAppDetailsUseCase(repository),
            toggleWishlistUseCase = ToggleWishlistUseCase(repository)
        )

    private val AppDetailsViewModel.content: AppDetailsState.Content
        get() = state.value as AppDetailsState.Content
}
