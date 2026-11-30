package com.edureminder.skytube.core.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import com.edureminder.skytube.core.common.DesktopDirs
import java.io.File

internal actual fun buildDatabase(scope: org.koin.core.scope.Scope): SkyTubeDatabase =
    Room.databaseBuilder<SkyTubeDatabase>(File(DesktopDirs.data, "skytube.db").absolutePath)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .fallbackToDestructiveMigrationOnDowngrade(true)
        .build()
