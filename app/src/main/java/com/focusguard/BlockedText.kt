package com.focusguard

import com.focusguard.core.domain.model.BlockReason

/** The block screen's headline and, when there's more to say, the line under it. */
internal data class BlockedText(
    val headline: String,
    val body: String? = null,
)

/** Text for a block of [label] (an app or site name), or of "This app" when the name is unknown. */
internal fun blockedText(
    reason: BlockReason,
    label: String?,
): BlockedText {
    val name = label ?: Copy.Blocked.THIS_APP
    return when (reason) {
        BlockReason.TIME_LIMIT_REACHED -> BlockedText(Copy.Blocked.limitReached(name), Copy.Blocked.LIMIT_RESETS)
        BlockReason.ALWAYS_BLOCKED -> BlockedText(Copy.Blocked.isBlocked(name))
        BlockReason.OUTSIDE_ALLOWED_WINDOW -> BlockedText(Copy.Blocked.isBlocked(name), Copy.Blocked.OUTSIDE_HOURS)
        BlockReason.CONTENT_FILTER -> BlockedText(Copy.Blocked.FEED_BLOCKED)
        BlockReason.WEBSITE_BLOCKED -> BlockedText(Copy.Blocked.WEBSITE_BLOCKED)
        BlockReason.BEDTIME -> BlockedText(Copy.Blocked.BEDTIME, Copy.Blocked.UNTIL_BEDTIME_ENDS)
    }
}
