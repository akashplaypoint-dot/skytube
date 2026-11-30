plugins {
    alias(libs.plugins.skytube.android.feature)
}

dependencies {
    implementation(projects.core.update)
    implementation(projects.core.playerui)
}
