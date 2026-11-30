package com.edureminder.skytube.di

import com.edureminder.skytube.navigation.UrlRouter
import com.edureminder.skytube.BuildConfig
import org.koin.core.qualifier.named
import org.koin.dsl.module

val appModule = module {
    single(named("updateUrl")) { BuildConfig.UPDATE_API_URL }
    single { UrlRouter(get(), get()) }
}
