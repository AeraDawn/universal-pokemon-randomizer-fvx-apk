// Only for checking: compiles the same randomizer core sources (and :compat) as an Android library,
// so Android Lint can check every Java API the core uses against the app's minimum Android version.
// (Lint doesn't check API levels in plain Java modules like :core.) Nothing here goes into the APK.
plugins {
    id("com.android.library")
}

val coreProject = project(":core")
val compatProject = project(":compat")

android {
    namespace = "com.uprfvx.corelint"
    compileSdk = 35

    defaultConfig {
        // keep in step with :app
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // as in :app, so lint knows which newer Java APIs are provided by desugaring
        isCoreLibraryDesugaringEnabled = true
    }

    sourceSets["main"].java.srcDirs(
        coreProject.layout.buildDirectory.dir("generated/upr-core/java").get().asFile,
        coreProject.file("src/main/java"),
        compatProject.file("src/main/java"),
    )

    lint {
        checkOnly += setOf("NewApi", "InlinedApi", "InvalidPackage")
        abortOnError = true
        textReport = true
        textOutput = file("build/reports/lint-results-core.txt")
    }
}

tasks.named("preBuild") {
    dependsOn(":core:prepareCoreSources")
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.addAll(listOf("-nowarn", "-Xlint:none"))
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.3")
}
