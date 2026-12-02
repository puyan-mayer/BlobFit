plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "app.blobfit"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.blobfit"
        minSdk = 26
        targetSdk = 35
        versionCode = providers.gradleProperty("blobfit.versionCode").get().toInt()
        versionName = providers.gradleProperty("blobfit.versionName").get()
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":core"))
}
