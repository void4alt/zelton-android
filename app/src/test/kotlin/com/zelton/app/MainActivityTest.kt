package com.zelton.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper
import java.io.File

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val tempFiles = mutableListOf<File>()

    @After
    fun teardown() {
        tempFiles.forEach { it.delete() }
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
    }

    @Test
    fun actionSendExtraStreamSurvivesRecreationBeforeConsumeAndDoesNotRetriggerAfterConsume() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val sharedFile = File.createTempFile("zelton_share_", ".txt", ctx.cacheDir).apply {
            writeText("hello from share intent")
        }.also { tempFiles.add(it) }
        val fileUri = Uri.fromFile(sharedFile)

        val sendIntent = Intent(ctx, MainActivity::class.java).apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, fileUri)
        }

        val initialController = Robolectric.buildActivity(MainActivity::class.java, sendIntent)
            .create()
            .start()
            .resume()
            .visible()

        composeRule.waitUntil(timeoutMillis = 15_000L) {
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.onAllNodesWithText("Local-First Utilities").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Local-First Utilities").assertIsDisplayed()

        val unconsumedBundle = Bundle()
        initialController.saveInstanceState(unconsumedBundle)
        initialController.pause().stop().destroy()
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()

        assertEquals(fileUri.toString(), unconsumedBundle.getString("zelton_incoming_file_uri"))

        // Recreate with a plain launcher-style intent so restoration can only come from savedInstanceState.
        val recreatedController = Robolectric.buildActivity(
            MainActivity::class.java,
            Intent(ctx, MainActivity::class.java)
        )
            .create(unconsumedBundle)
            .start()
            .resume()
            .visible()

        composeRule.waitUntil(timeoutMillis = 15_000L) {
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Skip").performClick()

        composeRule.waitUntil(timeoutMillis = 15_000L) {
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.onAllNodesWithText("Open with a matching tool:").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Open with a matching tool:").assertIsDisplayed()
        composeRule.onNodeWithText(sharedFile.name).assertIsDisplayed()

        // Dismiss the modal bottom sheet cleanly before destroying the activity.
        recreatedController.get().onBackPressedDispatcher.onBackPressed()
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        composeRule.waitForIdle()

        val consumedBundle = Bundle()
        recreatedController.saveInstanceState(consumedBundle)
        recreatedController.pause().stop().destroy()
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()

        assertNull(consumedBundle.getString("zelton_incoming_file_uri"))

        // Recreate after consumption even with the original ACTION_SEND intent; consumed URI must not re-trigger.
        val postConsumeController = Robolectric.buildActivity(MainActivity::class.java, sendIntent)
            .create(consumedBundle)
            .start()
            .resume()
            .visible()

        try {
            composeRule.waitUntil(timeoutMillis = 15_000L) {
                ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
                composeRule.onAllNodesWithText("Universal File Import").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitForIdle()
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.onNodeWithText("Open with a matching tool:").assertDoesNotExist()
        } finally {
            postConsumeController.pause().stop().destroy()
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        }
    }
}
