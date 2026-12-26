package com.flxrs.dankchat.data.repo.chat

import com.flxrs.dankchat.data.chat.ChatItem
import com.flxrs.dankchat.data.twitch.message.Message
import com.flxrs.dankchat.data.twitch.message.PrivMessage
import com.flxrs.dankchat.data.twitch.message.isSharedChatCopy
import com.flxrs.dankchat.data.twitch.message.sharedChatSourceId
import org.koin.core.annotation.Single

/** Every channel in a shared chat gets its own copy of a message, only one of them counts as mention and pings. */
@Single
class SharedChatDeduplicator {
    private val countedCopyIds =
        object : LinkedHashMap<String, String>() {
            override fun removeEldestEntry(eldest: Map.Entry<String, String>): Boolean = size > MAX_COUNTED_COPIES
        }

    fun withoutDuplicates(items: List<ChatItem>): List<ChatItem> = items.filterNot { it.message.isDuplicate() }

    private fun Message.isDuplicate(): Boolean = when {
        this !is PrivMessage || !isSharedChatCopy -> false

        // The source channel is added as well, the original counts
        sourceChannel != null -> true

        else -> countedCopyId(this) != id
    }

    // Live messages and history loads arrive concurrently
    private fun countedCopyId(copy: PrivMessage): String = synchronized(countedCopyIds) {
        countedCopyIds.putIfAbsent(copy.sharedChatSourceId, copy.id) ?: copy.id
    }

    private companion object {
        const val MAX_COUNTED_COPIES = 500
    }
}
