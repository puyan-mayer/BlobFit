plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    testImplementation(kotlin("test"))
}

tasks.test { useJUnitPlatform() }

// Renders every screen to PNG files in build/screens (no Android needed).
tasks.register<JavaExec>("screens") {
    dependsOn("testClasses")
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("app.blobfit.core.ScreenshotsKt")
    args = listOf(layout.buildDirectory.dir("screens").get().asFile.absolutePath)
}
