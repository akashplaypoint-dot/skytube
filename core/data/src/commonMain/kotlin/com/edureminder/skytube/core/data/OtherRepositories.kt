package com.edureminder.skytube.core.data

import com.edureminder.skytube.core.database.BookmarkDao
import com.edureminder.skytube.core.database.BookmarkEntity
import com.edureminder.skytube.core.database.HistoryDao
import com.edureminder.skytube.core.database.HistoryEntity
import com.edureminder.skytube.core.database.SearchHistoryDao
import com.edureminder.skytube.core.database.SearchQueryEntity
import com.edureminder.skytube.core.database.SiteDao
import com.edureminder.skytube.core.database.SiteEntity
import com.edureminder.skytube.core.database.asModel
import com.edureminder.skytube.core.datastore.SettingsDataSource
import com.edureminder.skytube.core.model.AppSettings
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart

internal class SettingsRepositoryImpl(private val source: SettingsDataSource) : SettingsRepository {
    override val settings = source.settings
    override suspend fun current() = source.current()
    override suspend fun update(transform: (AppSettings) -> AppSettings) = source.update(transform)
    override val defaultDownloadDir get() = source.defaultDownloadDir
}

internal class BrowserRepositoryImpl(
    private val siteDao: SiteDao,
    private val historyDao: HistoryDao,
    private val bookmarkDao: BookmarkDao,
    /** One-time flags kept beside the site list ("site_bilibili": the default added once to older lists). */
    private val flags: OneTimeFlags,
) : BrowserRepository {
    override val sites = siteDao.observe()
        .onStart {
            if (siteDao.count() == 0) siteDao.insertAll(DEFAULT_SITES)
            // Lists from before the built-in YouTube: add it on top and name the website "YouTube Web" (once; a
            // user who deletes either later keeps it deleted).
            else if (siteDao.countUrlOrName(YOUTUBE_URL, YOUTUBE_WEB) == 0) {
                siteDao.renameBuiltIn(YOUTUBE_WEB_URL, YOUTUBE_WEB)
                siteDao.insert(DEFAULT_SITES.first { it.url == YOUTUBE_URL })
            }
            // Sites added to the defaults later appear once in lists made before them (not again if deleted).
            if (!flags.isSet("site_bilibili")) {
                if (siteDao.countUrlOrName(BILIBILI_URL, "Bilibili") == 0 && siteDao.count() > 0) siteDao.insert(DEFAULT_SITES.first { it.url == BILIBILI_URL })
                flags.set("site_bilibili")
            }
            // Curated adult sites are added once for existing installations, then remain user-managed.
            ADULT_SITES.forEach { site ->
                val flag = "site_adult_" + site.name.lowercase().replace("[^a-z0-9]+".toRegex(), "_")
                if (!flags.isSet(flag)) {
                    if (siteDao.countUrlOrName(site.url, site.name) == 0 && siteDao.count() > 0) siteDao.insert(site)
                    flags.set(flag)
                }
            }
        }
        .map { list -> list.map { it.asModel() } }
    override val history = historyDao.observe().map { list -> list.map { it.asModel() } }
    override val bookmarks = bookmarkDao.observe().map { list -> list.map { it.asModel() } }
    override fun isBookmarked(url: String) = bookmarkDao.observeIsSaved(url)

    override suspend fun addSite(name: String, url: String) {
        siteDao.insert(SiteEntity(name = name, url = url, builtIn = false, position = 100))
    }

    override suspend fun deleteSites(ids: List<Long>) = siteDao.delete(ids)

    override suspend fun recordVisit(title: String, url: String) {
        if (url.startsWith("about:") || url.startsWith("data:")) return
        historyDao.deleteUrl(url)
        historyDao.insert(HistoryEntity(title = title.ifBlank { url }, url = url, visitedAt = System.currentTimeMillis()))
    }

    override suspend fun deleteHistory(id: Long) = historyDao.delete(id)
    override suspend fun clearHistory() = historyDao.clear()

    override suspend fun toggleBookmark(title: String, url: String) {
        val saved = bookmarks_contains(url)
        if (saved) bookmarkDao.deleteUrl(url)
        else bookmarkDao.insert(BookmarkEntity(title = title.ifBlank { url }, url = url, createdAt = System.currentTimeMillis()))
    }

    private suspend fun bookmarks_contains(url: String): Boolean =
        bookmarkDao.observeIsSaved(url).first()

    override suspend fun removeBookmark(url: String) = bookmarkDao.deleteUrl(url)

    companion object {
        const val STATUS_SAVER_URL = "skytube://status-saver"
        /** The app's own YouTube (the YouTube tab), recommended over the website. */
        const val YOUTUBE_URL = com.edureminder.skytube.core.model.BUILT_IN_YOUTUBE_URL
        private const val YOUTUBE_WEB_URL = "https://m.youtube.com/"
        private const val YOUTUBE_WEB = "YouTube Web"
        val DEFAULT_SITES = listOf(
            SiteEntity(name = "YouTube", url = YOUTUBE_URL, builtIn = true, position = -1),
            SiteEntity(name = YOUTUBE_WEB, url = YOUTUBE_WEB_URL, builtIn = true, position = 0),
            SiteEntity(name = "Instagram", url = "https://www.instagram.com/", builtIn = true, position = 1),
            SiteEntity(name = "Facebook", url = "https://m.facebook.com/", builtIn = true, position = 2),
            SiteEntity(name = "TikTok", url = "https://www.tiktok.com/", builtIn = true, position = 3),
            SiteEntity(name = "Status Saver", url = STATUS_SAVER_URL, builtIn = true, position = 4),
            SiteEntity(name = "Twitter/X", url = "https://x.com/", builtIn = true, position = 5),
            SiteEntity(name = "Dailymotion", url = "https://www.dailymotion.com/", builtIn = true, position = 6),
            SiteEntity(name = "Vimeo", url = "https://vimeo.com/", builtIn = true, position = 7),
            SiteEntity(name = "SoundCloud", url = "https://m.soundcloud.com/", builtIn = true, position = 8),
            SiteEntity(name = "Bilibili", url = BILIBILI_URL, builtIn = true, position = 9),
            SiteEntity(name = "XNXX", url = "https://www.xnxx.com/", builtIn = true, position = 10),
            SiteEntity(name = "xHamster", url = "https://xhamster.com/", builtIn = true, position = 11),
            SiteEntity(name = "XVideos", url = "https://www.xvideos.com/", builtIn = true, position = 12),
            SiteEntity(name = "Pornhub", url = "https://www.pornhub.com/", builtIn = true, position = 13),
            SiteEntity(name = "RedTube", url = "https://www.redtube.com/", builtIn = true, position = 14),
            SiteEntity(name = "YouPorn", url = "https://www.youporn.com/", builtIn = true, position = 15),
            SiteEntity(name = "SpankBang", url = "https://spankbang.com/", builtIn = true, position = 16),
            SiteEntity(name = "Tube8", url = "https://www.tube8.com/", builtIn = true, position = 17),
            SiteEntity(name = "Tnaflix", url = "https://www.tnaflix.com/", builtIn = true, position = 18),
            SiteEntity(name = "Eporner", url = "https://www.eporner.com/", builtIn = true, position = 19),
            SiteEntity(name = "DrTuber", url = "https://www.drtuber.com/", builtIn = true, position = 20),
            SiteEntity(name = "Beeg", url = "https://beeg.com/", builtIn = true, position = 21),
            SiteEntity(name = "HClips", url = "https://hclips.com/", builtIn = true, position = 22),
            SiteEntity(name = "Nuvid", url = "https://www.nuvid.com/", builtIn = true, position = 23),
            SiteEntity(name = "Chaturbate", url = "https://chaturbate.com/", builtIn = true, position = 24),
            SiteEntity(name = "Stripchat", url = "https://stripchat.com/", builtIn = true, position = 25),
            SiteEntity(name = "LiveJasmin", url = "https://www.livejasmin.com/", builtIn = true, position = 26),
            SiteEntity(name = "MyFreeCams", url = "https://www.myfreecams.com/", builtIn = true, position = 27),
            SiteEntity(name = "CamSoda", url = "https://www.camsoda.com/", builtIn = true, position = 28),
            SiteEntity(name = "ManyVids", url = "https://www.manyvids.com/", builtIn = true, position = 29),
        )
        val ADULT_SITES = DEFAULT_SITES.filter { it.position in 10..29 }
        private const val BILIBILI_URL = "https://m.bilibili.com/"
    }
}

internal class SearchHistoryRepositoryImpl(private val dao: SearchHistoryDao) : SearchHistoryRepository {
    override val recent = dao.observe().map { list -> list.map { it.query } }
    override suspend fun add(query: String) {
        if (query.isNotBlank()) dao.upsert(SearchQueryEntity(query.trim(), System.currentTimeMillis()))
    }
    override suspend fun remove(query: String) = dao.delete(query)
    override suspend fun clear() = dao.clear()
}
