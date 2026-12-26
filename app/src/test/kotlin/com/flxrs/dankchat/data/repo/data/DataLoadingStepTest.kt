package com.flxrs.dankchat.data.repo.data

import android.content.res.Resources
import com.flxrs.dankchat.R
import com.flxrs.dankchat.data.toUserId
import com.flxrs.dankchat.data.toUserName
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

internal class DataLoadingStepTest {
    private val resources: Resources = mockk {
        every { getString(R.string.data_loading_step_global_badges) } returns "Global Badges"
        every { getString(R.string.data_loading_step_channel_badges) } returns "Channel Badges"
        every { getString(R.string.data_loading_step_cheermotes) } returns "Cheermotes"
        every { getString(R.string.data_loading_step_follower_emotes) } returns "Follower Emotes"
        every { getString(R.string.data_loading_step_with_channels, *anyVararg()) } answers {
            val (step, channels) = secondArg<Array<Any>>()
            "$step ($channels)"
        }
    }

    @Test
    fun `failed channel steps are grouped with their channels`() {
        val channels = listOf("forsen".toUserName() to "1".toUserId(), "nymn".toUserName() to "2".toUserId())
        val steps = channels.flatMap { (channel, id) ->
            listOf(
                DataLoadingStep.ChannelBadges(channel, id),
                DataLoadingStep.ChannelCheermotes(channel, id),
                DataLoadingStep.ChannelFollowerEmotes(channel, id),
            )
        } + DataLoadingStep.GlobalBadges

        assertEquals(
            expected = listOf(
                "Global Badges",
                "Channel Badges (forsen, nymn)",
                "Cheermotes (forsen, nymn)",
                "Follower Emotes (forsen, nymn)",
            ),
            actual = steps.toDisplayStrings(resources),
        )
    }
}
