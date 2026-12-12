// Android build of the Universal Pokemon Randomizer FVX.
// This is a separate Gradle build from the desktop one in the parent folder, because the desktop
// build applies the plain Java plugin (and a Java 25 toolchain) to every subproject.
// It compiles the desktop project's own source folders; see core/build.gradle.kts.

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "upr-fvx-android"

include(":compat")
include(":core")
include(":app")
include(":corelint") // lint checks for the core, see corelint/build.gradle.kts
