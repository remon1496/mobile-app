package io.music_assistant.client.support.pages

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst

open class ItemListPage(private val title: String, composeTestRule: ComposeTestRule) : ComposePage(
    composeTestRule,
) {
    override fun assert() {
        composeTestRule.onAllNodesWithText(title).onFirst().assertIsDisplayed()
        assertNavBar(searchSelected = false)
    }
}
