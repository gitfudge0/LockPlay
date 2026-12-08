package com.lockplay.media

import android.media.session.PlaybackState

internal fun isSessionActive(state: Int?): Boolean =
    state != null &&
        state != PlaybackState.STATE_NONE &&
        state != PlaybackState.STATE_STOPPED &&
        state != PlaybackState.STATE_ERROR

/** Some players stream lyric lines through TITLE. Only retain a title across identifiable track updates. */
internal class TrackTitle {
    private var mediaId: String? = null
    private var queueId: Long? = null
    private var title = ""

    fun resolve(mediaId: String?, queueId: Long?, queueTitle: String?, metadataTitle: String): String {
        val sameItem = if (mediaId != null) {
            this.mediaId == mediaId && (this.queueId == null || queueId == null || this.queueId == queueId)
        } else {
            this.mediaId == null && queueId != null && this.queueId == queueId
        }
        this.mediaId = mediaId
        this.queueId = queueId
        title = queueTitle?.takeIf { it.isNotBlank() }
            ?: title.takeIf { sameItem && it.isNotBlank() }
            ?: metadataTitle
        return title
    }

    fun clear() {
        mediaId = null
        queueId = null
        title = ""
    }
}
