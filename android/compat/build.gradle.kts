// Stand-ins for the desktop-only Java APIs the randomizer uses: java.awt images and javax.imageio
// (for the core), Swing controls as plain models with Swing's event rules (for the desktop GUI's logic,
// with a FormLoader for its IntelliJ .form files), and two exception classes. Pure Java, so it is
// unit-tested on the desktop JVM against the real APIs.
plugins {
    `java-library`
    // lets Android Lint check this code too (Android API levels, desktop-only APIs)
    id("com.android.lint")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

lint {
    // same checks as the app's lint configuration, which also checks this module
    checkOnly += setOf("NewApi", "InlinedApi", "InvalidPackage")
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(17)
    options.encoding = "UTF-8"
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.10.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    // the PNG comparison test reads the image resources of the desktop project
    systemProperty("uprRepoRoot", rootProject.projectDir.parentFile.absolutePath)
    // the Swing comparison tests create Swing components, without a screen
    systemProperty("java.awt.headless", "true")
    testLogging {
        events("failed")
        showStandardStreams = true
    }
}
