package com.flxrs.dankchat.utils.extensions

import com.flxrs.dankchat.data.DisplayName
import com.flxrs.dankchat.data.UserId
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.api.eventapi.dto.messages.notification.ChannelModerateAction
import com.flxrs.dankchat.data.api.eventapi.dto.messages.notification.ChannelModerateDto
import com.flxrs.dankchat.data.api.eventapi.dto.messages.notification.TimeoutMetadata
import com.flxrs.dankchat.data.chat.ChatImportance
import com.flxrs.dankchat.data.chat.ChatItem
import com.flxrs.dankchat.data.irc.IrcMessage
import com.flxrs.dankchat.data.twitch.message.ModerationMessage
import com.flxrs.dankchat.data.twitch.message.PrivMessage
import com.flxrs.dankchat.utils.TextResource
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.time.Instant

internal class ModerationOperationsTest {
    private val forsen = UserName("forsen")
    private val pajlada = UserName("pajlada")

    @Test
    fun `timeout marks only the target user's messages in that channel`() {
        val items = listOf(
            item(id = "1", channel = forsen, user = "target"),
            item(id = "2", channel = forsen, user = "other"),
            item(id = "3", channel = pajlada, user = "target"),
        )

        val marked = items.markModeratedMessages(moderation(forsen, ModerationMessage.Action.Timeout(TextResource.Plain("10s")), targetUser = "target"))

        assertEquals(listOf(true, false, false), marked.map { (it.message as PrivMessage).timedOut })
        assertEquals(ChatImportance.DELETED, marked[0].importance)
        assertEquals(items[0].tag + 1, marked[0].tag)
    }

    @Test
    fun `clear marks every message in that channel`() {
        val items = listOf(
            item(id = "1", channel = forsen, user = "a"),
            item(id = "2", channel = forsen, user = "b"),
            item(id = "3", channel = pajlada, user = "a"),
        )

        val marked = items.markModeratedMessages(moderation(forsen, ModerationMessage.Action.Clear))

        assertEquals(listOf(true, true, false), marked.map { (it.message as PrivMessage).timedOut })
    }

    @Test
    fun `delete marks only the target message`() {
        val items = listOf(
            item(id = "1", channel = forsen, user = "a"),
            item(id = "2", channel = forsen, user = "a"),
        )

        val marked = items.markModeratedMessages(moderation(forsen, ModerationMessage.Action.Delete, targetMsgId = "2"))

        assertEquals(listOf(false, true), marked.map { (it.message as PrivMessage).timedOut })
    }

    @Test
    fun `unaffected or already timed out lists are returned unchanged`() {
        val items = listOf(item(id = "1", channel = forsen, user = "a", timedOut = true))

        assertSame(items, items.markModeratedMessages(moderation(forsen, ModerationMessage.Action.Ban, targetUser = "a")))
        assertSame(items, items.markModeratedMessages(moderation(forsen, ModerationMessage.Action.Ban, targetUser = "b")))
    }

    @Test
    fun `history drops a delete that is already shown as its EventSub version`() {
        val shown = listOf(ChatItem(moderation(forsen, ModerationMessage.Action.Delete, targetUser = "a", targetMsgId = "1", id = "eventsub", timestamp = 1_000, fromEventSource = true)))
        val history = listOf(
            ChatItem(moderation(forsen, ModerationMessage.Action.Delete, targetUser = "a", targetMsgId = "1", id = "irc", timestamp = 1_500)),
            ChatItem(moderation(forsen, ModerationMessage.Action.Delete, targetUser = "a", targetMsgId = "2", id = "other", timestamp = 1_500)),
        )

        assertEquals(listOf("other"), history.withoutShownModerationMessages(shown).map { it.message.id })
    }

    @Test
    fun `history keeps moderation of the same user outside the dedup window`() {
        val shown = listOf(ChatItem(moderation(forsen, ModerationMessage.Action.Ban, targetUser = "a", id = "eventsub", timestamp = 1_000, fromEventSource = true)))
        val history = listOf(
            ChatItem(moderation(forsen, ModerationMessage.Action.Ban, targetUser = "a", id = "same", timestamp = 2_000)),
            ChatItem(moderation(forsen, ModerationMessage.Action.Ban, targetUser = "a", id = "later", timestamp = 10_000)),
        )

        assertEquals(listOf("later"), history.withoutShownModerationMessages(shown).map { it.message.id })
    }

    @Test
    fun `live IRC delete after its EventSub version is discarded`() {
        val eventSub = moderation(forsen, ModerationMessage.Action.Delete, targetUser = "a", targetMsgId = "1", id = "eventsub", fromEventSource = true)
        val items = listOf(item(id = "1", channel = forsen, user = "a", timedOut = true), ChatItem(eventSub))

        val irc = moderation(forsen, ModerationMessage.Action.Delete, targetUser = "a", targetMsgId = "1", id = "irc")
        val result = items.replaceWithTimeout(irc, scrollBackLength = 500, onMessageRemoved = {})

        assertEquals(listOf("1", "eventsub"), result.map { it.message.id })
    }

    @Test
    fun `live EventSub delete replaces its IRC version`() {
        val irc = moderation(forsen, ModerationMessage.Action.Delete, targetUser = "a", targetMsgId = "1", id = "irc")
        val items = listOf(item(id = "1", channel = forsen, user = "a", timedOut = true), ChatItem(irc))

        val eventSub = moderation(forsen, ModerationMessage.Action.Delete, targetUser = "a", targetMsgId = "1", id = "eventsub", fromEventSource = true)
        val result = items.replaceWithTimeout(eventSub, scrollBackLength = 500, onMessageRemoved = {})

        assertEquals(listOf("1", "eventsub"), result.map { it.message.id })
    }

    @Test
    fun `clear reported by IRC and EventSub adds one line with moderator info`() {
        val irc = irc(target = null, timestamp = 1_000)
        val eventSub = eventSub(ChannelModerateAction.Clear, timestamp = 1_050)

        assertEquals(listOf(eventSub.id), applied(irc, eventSub).map { it.message.id })
        assertEquals(listOf(eventSub.id), applied(eventSub, irc).map { it.message.id })
    }

    @Test
    fun `second report of a clear keeps the messages sent after it`() {
        val cleared = listOf(item(id = "1", channel = forsen, user = "a")).apply(irc(target = null, timestamp = 1_000))
        val withNewMessage = cleared + item(id = "2", channel = forsen, user = "a")

        val result = withNewMessage.apply(eventSub(ChannelModerateAction.Clear, timestamp = 1_050))

        assertEquals(listOf(true, false), result.mapNotNull { (it.message as? PrivMessage)?.timedOut })
        assertEquals(ChatImportance.SYSTEM, result.single { it.message is ModerationMessage }.importance)
    }

    @Test
    fun `timeout duration does not depend on when the event arrives`() {
        listOf(ChannelModerateAction.Timeout, ChannelModerateAction.SharedChatTimeout).forEach { action ->
            val expected = eventSub(action, timestamp = 1_000).action

            assertEquals(expected, eventSub(action, timestamp = 1_950, delay = 100).action)
            assertEquals(expected, eventSub(action, timestamp = 1_000, delay = 100).action)
        }
    }

    @Test
    fun `two clears in a row are both shown`() {
        assertEquals(expected = 2, actual = applied(irc(target = null, timestamp = 1_000), irc(target = null, timestamp = 2_000)).size)
        assertEquals(
            expected = 2,
            actual =
                applied(
                    irc(target = null, timestamp = 1_000),
                    eventSub(ChannelModerateAction.Clear, timestamp = 1_050),
                    irc(target = null, timestamp = 2_000),
                    eventSub(ChannelModerateAction.Clear, timestamp = 2_050),
                ).size,
        )
    }

    @Test
    fun `two timeouts are counted twice in every order of their reports`() {
        val irc = listOf(irc(target = "target", timestamp = 1_000), irc(target = "target", timestamp = 1_010))
        val eventSub = listOf(eventSub(ChannelModerateAction.Timeout, timestamp = 1_050), eventSub(ChannelModerateAction.Timeout, timestamp = 1_060))

        val orders =
            listOf(
                listOf(irc[0], eventSub[0], irc[1], eventSub[1]),
                listOf(irc[0], irc[1], eventSub[0], eventSub[1]),
                listOf(eventSub[0], irc[0], eventSub[1], irc[1]),
                listOf(eventSub[0], eventSub[1], irc[0], irc[1]),
                irc,
                eventSub,
            )

        orders.forEach { order ->
            assertEquals(listOf(2), applied(*order.toTypedArray()).map { (it.message as ModerationMessage).stackCount })
        }
    }

    @Test
    fun `shared chat timeouts are counted from the first one`() {
        val timeouts = List(size = 3) { eventSub(ChannelModerateAction.SharedChatTimeout, timestamp = 1_000L + it) }

        assertEquals(listOf(3), applied(*timeouts.toTypedArray()).map { (it.message as ModerationMessage).stackCount })
    }

    private fun applied(vararg messages: ModerationMessage): List<ChatItem> = messages.fold(emptyList()) { items, message -> items.apply(message) }

    private fun List<ChatItem>.apply(message: ModerationMessage): List<ChatItem> = replaceOrAddModerationMessage(message, scrollBackLength = 500, onMessageRemoved = {})

    private fun irc(
        target: String?,
        timestamp: Long,
    ): ModerationMessage {
        val duration = target?.let { ";ban-duration=600" }.orEmpty()
        val targetParam = target?.let { " :$it" }.orEmpty()
        return ModerationMessage.parseClearChat(IrcMessage.parse("@room-id=1;tmi-sent-ts=$timestamp$duration :tmi.twitch.tv CLEARCHAT #forsen$targetParam"))
    }

    private fun eventSub(
        action: ChannelModerateAction,
        timestamp: Long,
        delay: Long = 0,
    ): ModerationMessage {
        val timeout =
            TimeoutMetadata(
                userId = UserId("9"),
                userLogin = UserName("target"),
                userName = DisplayName("target"),
                reason = null,
                expiresAt = Instant.fromEpochMilliseconds(timestamp + 600_000),
            )
        val dto =
            ChannelModerateDto(
                broadcasterUserId = UserId("1"),
                broadcasterUserLogin = forsen,
                broadcasterUserName = DisplayName("forsen"),
                sourceBroadcasterUserName = DisplayName("nymn"),
                moderatorUserId = UserId("2"),
                moderatorUserLogin = UserName("mod"),
                moderatorUserName = DisplayName("mod"),
                action = action,
                timeout = timeout.takeIf { action == ChannelModerateAction.Timeout },
                sharedChatTimeout = timeout.takeIf { action == ChannelModerateAction.SharedChatTimeout },
            )
        return ModerationMessage.parseModerationAction(id = "eventsub-$timestamp", timestamp = Instant.fromEpochMilliseconds(timestamp + delay), channel = forsen, data = dto)
    }

    private fun item(
        id: String,
        channel: UserName,
        user: String,
        timedOut: Boolean = false,
    ) = ChatItem(
        PrivMessage(
            id = id,
            channel = channel,
            sourceChannel = null,
            name = UserName(user),
            displayName = DisplayName(user),
            message = "message",
            timedOut = timedOut,
            tags = emptyMap(),
        ),
        isMentionTab = true,
    )

    private fun moderation(
        channel: UserName,
        action: ModerationMessage.Action,
        targetUser: String? = null,
        targetMsgId: String? = null,
        id: String = "moderation",
        timestamp: Long = 0,
        fromEventSource: Boolean = false,
    ) = ModerationMessage(
        timestamp = timestamp,
        id = id,
        channel = channel,
        action = action,
        targetUser = targetUser?.let(::UserName),
        targetMsgId = targetMsgId,
        fromEventSource = fromEventSource,
    )
}
