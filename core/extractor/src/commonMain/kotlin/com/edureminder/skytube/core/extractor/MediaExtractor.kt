package com.edureminder.skytube.core.extractor

import com.edureminder.skytube.core.model.ChannelDetails
import com.edureminder.skytube.core.model.Comment
import com.edureminder.skytube.core.model.ItemKind
import com.edureminder.skytube.core.model.MediaItem
import com.edureminder.skytube.core.model.MediaSection
import com.edureminder.skytube.core.model.Page
import com.edureminder.skytube.core.model.PlaylistDetails
import com.edureminder.skytube.core.model.SearchFilter
import com.edureminder.skytube.core.model.VideoDetails

/** Platform-agnostic contract for online media lookups (search, feeds, stream info). */
interface MediaExtractor {
    fun canHandle(url: String): Boolean
    fun linkKind(url: String): ItemKind?
    suspend fun suggestions(query: String): List<String>
    suspend fun search(query: String, filter: SearchFilter, page: Any? = null): Page<MediaItem>
    suspend fun trending(page: Any? = null): Page<MediaItem>
    suspend fun musicHome(): List<MediaSection>
    suspend fun details(url: String): VideoDetails
    suspend fun comments(url: String, page: Any? = null): Page<Comment>
    suspend fun channel(url: String, page: Any? = null): ChannelDetails
    suspend fun channelTab(url: String, tab: com.edureminder.skytube.core.model.ChannelTab, page: Any? = null): Page<MediaItem>
    suspend fun playlist(url: String, page: Any? = null): PlaylistDetails
}
