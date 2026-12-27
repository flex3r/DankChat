package com.flxrs.dankchat.ui.chat.history

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.flxrs.dankchat.R
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.ui.chat.suggestion.Suggestion
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

internal class MessageHistoryViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val forsen = HistoryChannel.Channel("forsen".toUserName())

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `suggestion replaces the last word`() {
        assertEquals(expected = "has:link from:forsen ", actual = applySuggestion("has:link from:fo"))
    }

    @Test
    fun `suggestion keeps the negation of the filter`() {
        assertEquals(expected = "-from:forsen ", actual = applySuggestion("-from:fo"))
        assertEquals(expected = "has:link !from:forsen ", actual = applySuggestion("has:link !from:fo"))
    }

    @Test
    fun `starts with the channel and query it is opened with`() {
        val viewModel = createViewModel(channel = forsen, query = "from:pajlada")

        assertEquals(expected = forsen, actual = viewModel.selectedChannel.value)
        assertEquals(expected = "from:pajlada ", actual = viewModel.searchFieldState.text.toString())
    }

    @Test
    fun `starts with an empty search without a query`() {
        val viewModel = createViewModel(channel = forsen)

        assertEquals(expected = "", actual = viewModel.searchFieldState.text.toString())
    }

    private fun createViewModel(
        channel: HistoryChannel = HistoryChannel.Global,
        query: String = "",
    ) = MessageHistoryViewModel(
        initialChannel = channel,
        initialQuery = query,
        chatMessageRepository = mockk(relaxed = true),
        usersRepository = mockk(),
        chatMessageMapper = mockk(),
        preferenceStore = mockk(relaxed = true),
        appearanceSettingsDataStore = mockk(relaxed = true),
        chatSettingsDataStore = mockk(relaxed = true),
        dispatchersProvider = mockk { every { default } returns testDispatcher },
    )

    private fun applySuggestion(input: String): String {
        val viewModel = createViewModel()
        viewModel.searchFieldState.setTextAndPlaceCursorAtEnd(input)
        viewModel.applySuggestion(Suggestion.FilterSuggestion("from:forsen", R.string.search_filter_user))
        return viewModel.searchFieldState.text.toString()
    }
}
