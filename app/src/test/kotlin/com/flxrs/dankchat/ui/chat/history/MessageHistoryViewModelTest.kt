package com.flxrs.dankchat.ui.chat.history

import com.flxrs.dankchat.R
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.ui.chat.suggestion.Suggestion
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class MessageHistoryViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val forsen = HistoryChannel.Channel("forsen".toUserName())
    private val nymn = HistoryChannel.Channel("nymn".toUserName())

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
    fun `picked channel and query are kept while the sheet stays open`() {
        val viewModel = createViewModel()
        viewModel.open(openId = 1, channel = forsen, query = "")
        viewModel.selectChannel(nymn)
        viewModel.insertText("has:link")

        viewModel.open(openId = 1, channel = forsen, query = "")

        assertEquals(expected = nymn, actual = viewModel.selectedChannel.value)
        assertEquals(expected = "has:link", actual = viewModel.searchFieldState.text.toString())
    }

    @Test
    fun `opening the sheet again applies its channel and query`() {
        val viewModel = createViewModel()
        viewModel.open(openId = 1, channel = forsen, query = "")
        viewModel.selectChannel(nymn)

        viewModel.open(openId = 2, channel = forsen, query = "from:pajlada")

        assertEquals(expected = forsen, actual = viewModel.selectedChannel.value)
        assertEquals(expected = "from:pajlada ", actual = viewModel.searchFieldState.text.toString())
    }

    private fun createViewModel() = MessageHistoryViewModel(
        initialChannel = HistoryChannel.Global,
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
        viewModel.insertText(input)
        viewModel.applySuggestion(Suggestion.FilterSuggestion("from:forsen", R.string.search_filter_user))
        return viewModel.searchFieldState.text.toString()
    }
}
