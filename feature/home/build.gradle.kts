plugins {
    alias(libs.plugins.skytube.kmp.feature)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(projects.core.download)
    }

    sourceSets.commonTest.dependencies {
        implementation(kotlin("test"))
    }
}
