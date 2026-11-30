pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "blobfit"
include(":core")
// The Android app needs the Android SDK and Google's Maven repo.
// Pass -PcoreOnly to build and test only the pure Kotlin core.
if (!providers.gradleProperty("coreOnly").isPresent) include(":app")
