// Plugins live on the root build script classpath so the Kotlin Android plugin can see the Android one.
// The Android Gradle plugin (from Google's Maven repo) is only loaded when the app module is part of the
// build, so `-PcoreOnly` builds and tests the core without Google's repo or an Android SDK.
buildscript {
    val withApp = !providers.gradleProperty("coreOnly").isPresent
    repositories {
        if (withApp) google()
        mavenCentral()
        gradlePluginPortal()
    }
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.1.21")
        if (withApp) classpath("com.android.tools.build:gradle:8.7.3")
    }
}
