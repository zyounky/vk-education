package com.example.vkeducation.presentation.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso.pressBack
import com.example.vkeducation.R
import com.example.vkeducation.domain.model.AppDetails
import com.example.vkeducation.presentation.ui.theme.VKEDUCATIONTheme
import org.junit.Rule
import org.junit.Test

class ScreenshotViewerTest {
    @get:Rule
    val compose = createComposeRule()

    private val first = "android.resource://com.example.vkeducation/${R.drawable.ic_catalog_app}"
    private val second = "android.resource://com.example.vkeducation/${R.drawable.ic_wishlist_filled}"
    private val last = "android.resource://com.example.vkeducation/${R.drawable.ic_wishlist_outline}"
    private val missing = "file:///missing-screenshot.png"

    @Test
    fun emptyListOmitsSectionAndViewer() {
        showCard(emptyList())
        compose.onNodeWithText("Скриншоты").assertDoesNotExist()
        compose.onNodeWithContentDescription("Скриншот 1").assertDoesNotExist()
        assertCardVisible()
    }

    @Test
    fun singleImageDisablesBothDirectionsAndClosesToCard() {
        showCard(listOf(first))
        open(1)
        compose.onNodeWithText("1 из 1").assertIsDisplayed()
        assertLoaded(1)
        compose.onNodeWithText("Предыдущий").assertIsNotEnabled()
        compose.onNodeWithText("Следующий").assertIsNotEnabled()
        compose.onNodeWithText("Закрыть").performClick()
        assertCardVisible()
    }

    @Test
    fun opensTappedImageAndStopsAtBothEnds() {
        showCard(listOf(first, second, last))
        open(2)
        compose.onNodeWithText("2 из 3").assertIsDisplayed()
        assertLoaded(2)
        compose.onNodeWithText("Следующий").assertIsEnabled()
        compose.onNodeWithText("Предыдущий").assertIsEnabled().performClick()
        compose.onNodeWithText("1 из 3").assertIsDisplayed()
        compose.onNodeWithText("Предыдущий").assertIsNotEnabled()
        compose.onNodeWithText("Следующий").performClick()
        compose.onNodeWithText("Следующий").performClick()
        compose.onNodeWithText("3 из 3").assertIsDisplayed()
        assertLoaded(3)
        compose.onNodeWithText("Следующий").assertIsNotEnabled()
        compose.onNodeWithText("Предыдущий").assertIsEnabled()
        pressBack()
        assertCardVisible()
    }

    @Test
    fun failedImageCanBeSkippedAndClosed() {
        showCard(listOf(first, missing, last))
        open(2)
        assertError()
        compose.onNodeWithText("Следующий").performClick()
        assertLoaded(3)
        compose.onNodeWithText("Не удалось загрузить снимок").assertDoesNotExist()
        compose.onNodeWithText("Предыдущий").performClick()
        assertError()
        compose.onNodeWithText("Закрыть").performClick()
        assertCardVisible()
        open(1)
        assertLoaded(1)
        pressBack()
        assertCardVisible()
    }

    @Test
    fun restoresPositionAndDropsStaleSelectionWhenListChanges() {
        val restoration = StateRestorationTester(compose)
        val images = mutableStateOf(listOf(first, second, last))
        restoration.setContent { Card(images.value) }
        open(1)
        compose.onNodeWithText("Следующий").performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("2 из 3").assertIsDisplayed()
        assertLoaded(2)
        compose.runOnIdle { images.value = listOf(first) }
        assertCardVisible()
        open(1)
        compose.onNodeWithText("1 из 1").assertIsDisplayed()
    }

    private fun open(number: Int) {
        compose.onNodeWithContentDescription("Скриншот $number").performScrollTo().performClick()
    }

    private fun assertLoaded(number: Int) {
        val image = hasContentDescription("Скриншот $number") and hasAnyAncestor(isDialog())
        compose.waitUntil(5_000) { compose.onAllNodes(image).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(image).assertIsDisplayed()
    }

    private fun assertError() {
        val error = "Не удалось загрузить снимок"
        compose.waitUntil(5_000) { compose.onAllNodesWithText(error).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(error).assertIsDisplayed()
    }

    private fun assertCardVisible() {
        compose.onNode(isDialog()).assertDoesNotExist()
        compose.onNodeWithText("QuickNote").assertIsDisplayed()
    }

    private fun showCard(urls: List<String>) {
        compose.setContent { Card(urls) }
    }

    @Composable
    private fun Card(urls: List<String>) {
        val app = AppDetails(
            name = "QuickNote",
            developer = "QuickSoft",
            category = "Заметки",
            ageRating = 3,
            size = 8.2,
            iconUrl = null,
            screenshots = urls,
            description = "Блокнот"
        )
        VKEDUCATIONTheme {
            AppDetailsContent(state = AppDetailsState.Content(app), onInstallClick = {})
        }
    }
}
