package com.flxrs.dankchat.data.repo.chat

internal sealed interface SendWaitNotice {
    val durationSeconds: Int

    data class SlowMode(
        override val durationSeconds: Int,
    ) : SendWaitNotice

    data class Timeout(
        override val durationSeconds: Int,
    ) : SendWaitNotice
}

/**
 * Reads the remaining wait from a rejected message, [reasonId] is either an IRC notice id or a Helix drop reason code.
 */
internal fun parseSendWaitNotice(
    reasonId: String?,
    message: String,
): SendWaitNotice? = when (reasonId) {
    "msg_slowmode", "slow_mode" -> SLOW_MODE_REMAINING_REGEX.findSeconds(message)?.let(SendWaitNotice::SlowMode)
    "msg_timedout", "user_timed_out" -> TIMEOUT_REMAINING_REGEX.findSeconds(message)?.let(SendWaitNotice::Timeout)
    else -> null
}

private fun Regex.findSeconds(message: String): Int? = find(message)?.groupValues?.get(1)?.toIntOrNull()

private val SLOW_MODE_REMAINING_REGEX = Regex("talk again in (\\d+) seconds")
private val TIMEOUT_REMAINING_REGEX = Regex("timed out for (\\d+) more seconds")
