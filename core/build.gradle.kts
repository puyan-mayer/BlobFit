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

// The version shown in About comes from gradle.properties, the same place the APK reads it.
val buildInfoDir = layout.buildDirectory.dir("generated/buildinfo")
val genBuildInfo = tasks.register("genBuildInfo") {
    val name = providers.gradleProperty("blobfit.versionName")
    val code = providers.gradleProperty("blobfit.versionCode")
    inputs.property("name", name)
    inputs.property("code", code)
    outputs.dir(buildInfoDir)
    doLast {
        val f = buildInfoDir.get().file("app/blobfit/core/BuildInfo.kt").asFile
        f.parentFile.mkdirs()
        f.writeText(
            "package app.blobfit.core\n\n/** Generated from gradle.properties. Do not edit. */\n" +
                "object BuildInfo {\n    const val VERSION_NAME = \"${name.get()}\"\n    const val VERSION_CODE = ${code.get()}\n}\n"
        )
    }
}
kotlin.sourceSets["main"].kotlin.srcDir(genBuildInfo.map { buildInfoDir.get() })

// Warnings are treated as errors so they cannot pile up.
kotlin { compilerOptions { allWarningsAsErrors.set(true) } }
