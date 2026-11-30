package com.edureminder.skytube.desktop

import com.edureminder.skytube.desktop.player.DesktopPlayer
import com.edureminder.skytube.desktop.player.DesktopMusic
import com.edureminder.skytube.desktop.screens.VideoPageViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The desktop app's own pieces: the libVLC player and the screens that differ from the phone's. */
val desktopModule = module {
    single { DesktopPlayer(get(), get()) }
    single { DesktopMusic(get(), get()) }
    viewModel { (url: String) -> VideoPageViewModel(url, get()) }
}
