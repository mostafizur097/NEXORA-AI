package com.example

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.nexora.core.CrashGuard
import com.example.nexora.data.ChatMessageEntity
import com.example.nexora.data.NexoraDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityStartupTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun fullStartupToDashboardAndTabsWorks() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertNull(CrashGuard.readLastCrash(ctx))

        composeRule.mainClock.advanceTimeBy(1500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboard_start_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.mainClock.advanceTimeBy(150L)
            composeRule.onAllNodes(hasTestTag("command_input")).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("command_input").assertExists()
        composeRule.onNodeWithTag("open_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_close_button").assertExists()
        composeRule.onNodeWithTag("drawer_close_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_chat").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_message_input").assertExists()
        composeRule.onNodeWithTag("nav_agent").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tools").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onRoot().assertExists()
        assertNull(CrashGuard.readLastCrash(ctx))
    }

    @Test
    fun roomDatabaseInsertAndObserveWorks() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, NexoraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.nexoraDao()
            dao.insertMessage(ChatMessageEntity(role = "user", text = "হ্যালো", language = "bn"))
            val list = dao.observeMessages().first()
            assertEquals(1, list.size)
            assertEquals("হ্যালো", list[0].text)
        } finally {
            db.close()
        }
    }
}
