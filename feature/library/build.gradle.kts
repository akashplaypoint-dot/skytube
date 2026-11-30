plugins {
    alias(libs.plugins.skytube.android.feature)
}

dependencies {
    implementation(projects.core.download)
    implementation(projects.core.media)
    implementation(libs.coil.video)
}
