package com.edureminder.skytube.di

import com.edureminder.skytube.feature.browser.browserModule
import com.edureminder.skytube.feature.gallery.galleryModule
import com.edureminder.skytube.feature.home.homeModule
import com.edureminder.skytube.feature.library.libraryModule
import com.edureminder.skytube.feature.search.searchModule
import com.edureminder.skytube.feature.settings.settingsModule
import com.edureminder.skytube.feature.tools.toolsModule
import com.edureminder.skytube.feature.video.videoModule

/** Add a feature's Koin module here when adding a new feature module. */
val featureModules = listOf(appModule, homeModule, searchModule, videoModule, libraryModule,
    browserModule, settingsModule, toolsModule, galleryModule,
)
