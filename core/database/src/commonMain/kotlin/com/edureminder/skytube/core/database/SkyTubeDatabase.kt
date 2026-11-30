package com.edureminder.skytube.core.database

import androidx.room.Database
import androidx.room.ConstructedBy
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import org.koin.dsl.module

@Database(
    entities = [
        DownloadEntity::class, SiteEntity::class, HistoryEntity::class, BookmarkEntity::class, SearchQueryEntity::class,
        DeletedHistoryEntity::class, PlayHistoryEntity::class, SavedVideoEntity::class,
        BulkJobEntity::class, BulkItemEntity::class, LocalPlaylistEntity::class, LocalPlaylistItemEntity::class,
        SubscriptionEntity::class,
    ],
    version = 10,
    exportSchema = false,
)
@ConstructedBy(SkyTubeDatabaseConstructor::class)
abstract class SkyTubeDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun siteDao(): SiteDao
    abstract fun historyDao(): HistoryDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun deletedHistoryDao(): DeletedHistoryDao
    abstract fun playHistoryDao(): PlayHistoryDao
    abstract fun savedVideoDao(): SavedVideoDao
    abstract fun bulkDao(): BulkDao
    abstract fun localPlaylistDao(): LocalPlaylistDao
    abstract fun subscriptionDao(): SubscriptionDao
}

/** Room's generated constructor for each platform. */
@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object SkyTubeDatabaseConstructor : RoomDatabaseConstructor<SkyTubeDatabase> {
    override fun initialize(): SkyTubeDatabase
}

/** Opens the app database: Android keeps its file and migrations, desktop stores it in the app's data folder. */
internal expect fun buildDatabase(scope: org.koin.core.scope.Scope): SkyTubeDatabase

val databaseModule = module {
    single { buildDatabase(this) }
    single { get<SkyTubeDatabase>().downloadDao() }
    single { get<SkyTubeDatabase>().bulkDao() }
    single { get<SkyTubeDatabase>().localPlaylistDao() }
    single { get<SkyTubeDatabase>().subscriptionDao() }
    single { get<SkyTubeDatabase>().siteDao() }
    single { get<SkyTubeDatabase>().historyDao() }
    single { get<SkyTubeDatabase>().bookmarkDao() }
    single { get<SkyTubeDatabase>().searchHistoryDao() }
    single { get<SkyTubeDatabase>().deletedHistoryDao() }
    single { get<SkyTubeDatabase>().playHistoryDao() }
    single { get<SkyTubeDatabase>().savedVideoDao() }
}
