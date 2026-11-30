plugins {
    alias(libs.plugins.skytube.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(libs.kotlinx.serialization.json)
        implementation(projects.core.model)
        implementation(projects.core.common)
        implementation(libs.cmp.navigation.compose)
    }

    sourceSets.commonTest.dependencies {
        implementation(kotlin("test"))
    }
}
