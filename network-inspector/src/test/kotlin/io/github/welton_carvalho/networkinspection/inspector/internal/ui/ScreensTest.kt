package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorTheme
import io.mockk.mockk
import io.mockk.verify
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ScreensTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val onUserIntent = mockk<(NetworkInspectorUserIntent) -> Unit>(relaxed = true)

    @Test
    fun `empty state shows the empty message`() {
        launch(NetworkInspectorUiState.Empty)

        composeTestRule.onNodeWithTag(TestTags.EMPTY).assertIsDisplayed()
    }

    @Test
    fun `closed state renders nothing`() {
        launch(NetworkInspectorUiState.Closed)

        composeTestRule.onNodeWithTag(TestTags.EMPTY).assertDoesNotExist()
        composeTestRule.onNodeWithTag(TestTags.LIST).assertDoesNotExist()
    }

    @Test
    fun `success state lists the logs`() {
        launch(NetworkInspectorUiState.Success(persistentListOf(log("id-1"), log("id-2"))))

        composeTestRule.onNodeWithTag(TestTags.LIST).assertIsDisplayed()
        assertEquals(2, composeTestRule.onAllNodesWithTag(TestTags.LOG).fetchSemanticsNodes().size)
    }

    @Test
    fun `a search without results shows its empty state`() {
        launch(NetworkInspectorUiState.Success(persistentListOf(), searchQuery = "x"))

        composeTestRule.onNodeWithTag(TestTags.SEARCH_EMPTY).assertIsDisplayed()
        composeTestRule.onNodeWithTag(TestTags.LIST).assertDoesNotExist()
    }

    @Test
    fun `clicking a log and the clear action emits intents`() {
        launch(NetworkInspectorUiState.Success(persistentListOf(log("id-1"))))

        composeTestRule.onNodeWithTag(TestTags.LOG).performClick()
        composeTestRule.onNodeWithTag(TestTags.CLEAR).performClick()

        verify { onUserIntent(NetworkInspectorUserIntent.LogSelected("id-1")) }
        verify { onUserIntent(NetworkInspectorUserIntent.LogsCleared) }
    }

    @Test
    fun `detail shows every section with its own copy action`() {
        launch(NetworkInspectorUiState.Detail(detail()))

        composeTestRule.onNodeWithText("REQUEST HEADERS").assertIsDisplayed()
        composeTestRule.onNodeWithText(HEADERS).assertIsDisplayed()
        composeTestRule.onNodeWithText("RESPONSE BODY").assertIsDisplayed()
        composeTestRule.onNodeWithText(BODY).assertIsDisplayed()
        assertEquals(2, composeTestRule.onAllNodesWithTag(TestTags.DETAIL_COPY).fetchSemanticsNodes().size)
    }

    @Test
    fun `copy actions put the section, url and curl on the clipboard`() {
        launch(NetworkInspectorUiState.Detail(detail()))

        composeTestRule.onAllNodesWithTag(TestTags.DETAIL_COPY)[0].performClick()
        assertEquals(HEADERS, clipboardText())
        composeTestRule.onNodeWithTag(TestTags.DETAIL_COPY_URL).performClick()
        assertEquals(URL, clipboardText())
        composeTestRule.onNodeWithTag(TestTags.DETAIL_CURL).performClick()
        assertEquals(CURL, clipboardText())
    }

    @Test
    fun `copying a section larger than a chunk copies it whole`() {
        val content = (1..400).joinToString("\n") { """{"id":"$it"}""" }
        val section = NetworkInspectorLogSectionUiModel(NetworkInspectorLogSectionKind.RESPONSE_BODY, content)
        launch(NetworkInspectorUiState.Detail(detail().copy(sections = persistentListOf(section))))

        composeTestRule.onAllNodesWithTag(TestTags.DETAIL_COPY)[0].performClick()

        assertEquals(content, clipboardText())
    }

    @Test
    fun `back emits DetailDismissed`() {
        launch(NetworkInspectorUiState.Detail(detail()))

        composeTestRule.onNodeWithTag(TestTags.DETAIL_BACK).performClick()

        verify { onUserIntent(NetworkInspectorUserIntent.DetailDismissed) }
    }

    private fun launch(state: NetworkInspectorUiState) {
        composeTestRule.setContent {
            NetworkInspectorTheme { NetworkInspectorContent(state = state, onUserIntent = onUserIntent) }
        }
    }

    private fun clipboardText(): String? {
        composeTestRule.waitForIdle()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        return clipboard.primaryClip?.getItemAt(0)?.text?.toString()
    }

    private fun log(id: String) = NetworkInspectorLogUiModel(
        id = id,
        method = "GET",
        url = "https://example.com/$id",
        statusCode = "200",
        statusKind = NetworkInspectorStatusKind.SUCCESS,
        durationMs = 12L,
    )

    private fun detail() = NetworkInspectorLogDetailUiModel(
        id = "id-1",
        method = "GET",
        url = URL,
        statusCode = "200",
        statusKind = NetworkInspectorStatusKind.SUCCESS,
        durationMs = 12L,
        curlCommand = CURL,
        sections = persistentListOf(
            NetworkInspectorLogSectionUiModel(NetworkInspectorLogSectionKind.REQUEST_HEADERS, HEADERS),
            NetworkInspectorLogSectionUiModel(NetworkInspectorLogSectionKind.RESPONSE_BODY, BODY),
        ),
    )

    private companion object {
        const val HEADERS = "Accept: application/json"
        const val BODY = """{"items":[]}"""
        const val URL = "https://example.com/items"
        const val CURL = "curl -X GET '$URL'"
    }
}
