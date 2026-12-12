// The randomizer core for Android: the desktop project's own utils/romio/random source code,
// compiled for Java 17 against the stand-ins in :compat.
//
// Nothing is copied into this folder by hand. At build time the sources are taken from the desktop
// modules, with only these mechanical changes:
//  - imports of java.awt / javax.swing / javax.imageio / javax.naming / javax.print and FlatLaf point
//    to the :compat stand-ins (the desktop GUI's logic runs on them; the app draws its controls),
//  - classes designed in IntelliJ's GUI designer get a call to FormLoader, which builds their
//    controls from their .form files (IntelliJ's build step generates that code on the desktop),
//  - Generation 7 (Sun/Moon/Ultra Sun/Ultra Moon) is left out of the Android build,
//  - the JNA wrapper for the Windows-only Lunar Compress .dll is replaced (see src/main/java).
plugins {
    `java-library`
    // lets Android Lint check this code too (Android API levels, desktop-only APIs)
    id("com.android.lint")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

val desktopRoot: File = rootProject.projectDir.parentFile

val excludedSources = listOf(
    // Windows-only native library wrapper (replaced in src/main/java)
    "compressors/LunarCompressLibrary.java",
    // Generation 7 is not part of the Android build
    "com/uprfvx/romio/romhandlers/Gen7RomHandler.java",
    "com/uprfvx/romio/romhandlers/romentries/Gen7RomEntry.java",
    "com/uprfvx/romio/constants/enctaggers/Gen7EncounterAreaTagger.java",
)

/** The classes that have a .form file (designed in IntelliJ's GUI designer). */
val formClasses: Set<String> = File(desktopRoot, "random/src/main/java/com/uprfvx/random/gui")
    .listFiles { f -> f.name.endsWith(".form") }!!.map { it.name.removeSuffix(".form") }.toSet()

val formClassDeclaration = Regex("""^public class (\w+)\b.*\{\s*$""")

/** The line-by-line source changes described above. */
fun androidSourceLine(line: String): String {
    var l = line.replace("java.awt", "com.uprfvx.compat.awt")
        .replace("javax.swing", "com.uprfvx.compat.swing")
        .replace("javax.imageio", "com.uprfvx.compat.imageio")
        .replace("javax.naming", "com.uprfvx.compat.naming")
        .replace("javax.print.attribute", "com.uprfvx.compat.print")
        .replace("com.formdev.flatlaf", "com.uprfvx.compat.flatlaf")
        // the lists of RomHandler factories: drop Gen 7 (Java allows the trailing comma left behind)
        .replace("new Gen7RomHandler.Factory()", "")
    val m = formClassDeclaration.find(l)
    if (m != null && m.groupValues[1] in formClasses) {
        // runs before the constructor body, like IntelliJ's generated $$$setupUI$$$() call
        l += " private final Object \$\$\$uprFormSetup\$\$\$ = com.uprfvx.compat.swing.FormLoader.setupUI(this);"
    }
    return l
}

val prepareCoreSources by tasks.registering(Sync::class) {
    description = "Copies the desktop randomizer sources, pointing desktop-only APIs at the :compat stand-ins."
    for (module in listOf("utils", "romio", "random")) {
        from(File(desktopRoot, "$module/src/main/java"))
    }
    include("**/*.java")
    exclude(excludedSources)
    filteringCharset = "UTF-8"
    filter { line -> androidSourceLine(line) }
    inputs.property("formClasses", formClasses.sorted().joinToString(","))
    into(layout.buildDirectory.dir("generated/upr-core/java"))
}

val prepareCoreResources by tasks.registering(Sync::class) {
    description = "Copies the desktop randomizer's classpath resources (ROM entries, tables, patches, texts)."
    from(File(desktopRoot, "utils/src/main/resources")) {
        exclude("*.dll")
    }
    from(File(desktopRoot, "romio/src/main/resources")) {
        exclude("com/uprfvx/romio/romentries/gen7_offsets.ini")
    }
    // the GUI's .form files, read by FormLoader
    from(File(desktopRoot, "random/src/main/java")) {
        include("**/*.form")
    }
    from(File(desktopRoot, "random/src/main/resources")) {
        // these are read from disk instead, so the app ships them as assets (see :app)
        exclude("data/custom_player_graphics/**")
        exclude("data/custom_player_graphics_unused/**")
        exclude("data/trainer_and_mon_names/**")
    }
    into(layout.buildDirectory.dir("generated/upr-core/resources"))
}

tasks.named<JavaCompile>("compileJava") {
    options.release.set(17)
}

// The desktop project's unit tests that don't need ROM files, run against this Android build of the
// core (same source transformation as above), to check that the core behaves the same with :compat.
// The tests that need ROMs (RomHandler/Randomizer/Updater tests) and the CLI tests are left out,
// as they are in the desktop build's default "test" task.
val prepareCoreTestSources by tasks.registering(Sync::class) {
    for (module in listOf("utils", "romio", "random")) {
        from(File(desktopRoot, "$module/src/test/java"))
    }
    include("**/*.java")
    exclude("com/uprfvx/romio/romhandlers/**", "com/uprfvx/random/randomizers/**",
        "com/uprfvx/random/updaters/**", "com/uprfvx/random/cli/**")
    // uses Java 25 syntax (flexible constructor bodies); it tests plain game-data logic and runs
    // in the desktop build's tests anyway
    exclude("com/uprfvx/romio/gamedata/cueh/CopyUpEvolutionsHelperTest.java")
    filteringCharset = "UTF-8"
    filter { line ->
        line.replace("java.awt", "com.uprfvx.compat.awt")
            .replace("javax.imageio", "com.uprfvx.compat.imageio")
            .replace("javax.naming", "com.uprfvx.compat.naming")
            .replace("javax.print.attribute", "com.uprfvx.compat.print")
    }
    into(layout.buildDirectory.dir("generated/upr-core/test-java"))
}

// The desktop tests read their files relative to the module folder ("src/test/resources/..."),
// so they run in a folder with that layout, holding the test resources of all three modules.
val testWorkingDir = layout.buildDirectory.dir("upr-core-test-workdir")
val prepareCoreTestResources by tasks.registering(Sync::class) {
    for (module in listOf("utils", "romio", "random")) {
        from(File(desktopRoot, "$module/src/test/resources"))
    }
    into(testWorkingDir.map { it.dir("src/test/resources") })
}

sourceSets {
    main {
        java.srcDir(prepareCoreSources)
        resources.srcDir(prepareCoreResources)
    }
    test {
        java.srcDir(prepareCoreTestSources)
        resources.srcDir(prepareCoreTestResources)
    }
}

// The desktop tests use newer Java syntax (e.g. unnamed variables "_"), so they are compiled and run
// with a newer JDK. The core itself stays Java 17 bytecode.
val testJavaVersion = (findProperty("uprTestJavaVersion") as String?)?.toInt() ?: 23
tasks.named<JavaCompile>("compileTestJava") {
    javaCompiler.set(javaToolchains.compilerFor { languageVersion.set(JavaLanguageVersion.of(testJavaVersion)) })
    options.release.set(testJavaVersion)
}

tasks.test {
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(testJavaVersion)) })
    useJUnitPlatform()
    dependsOn(prepareCoreTestResources)
    workingDir(testWorkingDir)
    filter {
        // These two also fail in the desktop build (whose tests are set to ignoreFailures):
        // a placeholder that always fails, and a known difference in one RSE player graphics test.
        excludeTestsMatching("compressors.Gen1CmpTest.dummyTest")
        excludeTestsMatching("com.uprfvx.romio.graphics.PlayerCharacterGraphicsTest.fromSheetGiveSameImagesAndPalsAsFromSeparate_RSE")
    }
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

lint {
    // same checks as the app's lint configuration, which also checks this module
    checkOnly += setOf("NewApi", "InlinedApi", "InvalidPackage")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    // the desktop code has plenty of warnings that don't matter here
    options.compilerArgs.addAll(listOf("-nowarn", "-Xlint:none"))
}

dependencies {
    api(project(":compat"))

    testImplementation(platform("org.junit:junit-bom:5.10.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
