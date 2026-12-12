import java.util.regex.Pattern

plugins {
    id("com.android.application")
}

val desktopRoot: File = rootProject.projectDir.parentFile

// Use the randomizer's own version (com.uprfvx.random.Version.LATEST) for the app version.
val versionSource = File(desktopRoot, "random/src/main/java/com/uprfvx/random/Version.java").readText()
val versionMatch = Pattern.compile("LATEST\\s*=\\s*new Version\\((\\d+),\\s*\"([^\"]+)\"").matcher(versionSource)
check(versionMatch.find()) { "Could not read Version.LATEST from Version.java" }
val randomizerVersionId = versionMatch.group(1).toInt()
val randomizerVersionName = versionMatch.group(2)

// Files the randomizer reads from its "data" folder on disk (custom names, Custom Player Graphics),
// plus Settings.java, which the settings editor reads to list the settings in their original order.
val prepareAppAssets by tasks.registering(Sync::class) {
    from(File(desktopRoot, "random/src/main/resources/data")) {
        include("custom_player_graphics/**", "trainer_and_mon_names/**", "readme.txt")
        into("data")
    }
    from(File(desktopRoot, "random/src/main/java/com/uprfvx/random/Settings.java")) {
        rename { "Settings.java.txt" }
    }
    into(layout.buildDirectory.dir("generated/upr-assets"))
}

android {
    namespace = "com.uprfvx.android"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.uprfvx.android"
        minSdk = 26
        targetSdk = 35
        versionCode = randomizerVersionId
        versionName = "$randomizerVersionName-android"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        // A key kept in the repository, so every build (CI or local) is signed the same way and
        // new APKs install as updates. It is public, so it proves nothing about who built an APK.
        create("shared") {
            storeFile = rootProject.file("upr-fvx-android.keystore")
            storePassword = "uprfvx-android"
            keyAlias = "upr-fvx"
            keyPassword = "uprfvx-android"
        }
    }

    buildTypes {
        release {
            // no shrinking: the settings editor and the core use reflection and Java resources
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("shared")
        }
        debug {
            signingConfig = signingConfigs.getByName("shared")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // Java 9-17 library APIs (Path.of, Stream.toList, ...) used by the core, for older Android versions
        isCoreLibraryDesugaringEnabled = true
    }

    // (a plain folder: AGP doesn't take a task here; preBuild depends on prepareAppAssets below)
    sourceSets["main"].assets.srcDir(prepareAppAssets.get().destinationDir)

    packaging {
        resources {
            excludes += listOf("META-INF/LICENSE*", "META-INF/NOTICE*")
        }
    }

    lint {
        // Check the app and the randomizer core for Android API levels above minSdk and for
        // Java APIs that don't exist on Android.
        checkDependencies = true
        checkOnly += setOf("NewApi", "InlinedApi", "InvalidPackage")
        abortOnError = true
        textReport = true
        textOutput = file("build/reports/lint-results-release.txt")
    }
}

tasks.named("preBuild") {
    dependsOn(prepareAppAssets)
}

base {
    archivesName.set("UPR-FVX-$randomizerVersionName-android")
}

dependencies {
    implementation(project(":core"))
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.3")

    // only for the on-device tests (src/androidTest); the app itself uses no libraries
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
