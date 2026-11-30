plugins {
    alias(libs.plugins.skytube.android.feature)
}

dependencies {
    implementation(projects.core.media)
    implementation(projects.core.playerui)
}
