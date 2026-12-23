// Gradle 9.9.3 pins the embedded Kotlin annotations (`strictly 13.0`) while the
// plugin classpath pulls kotlin-stdlib 2.4.x + workspace-bom 26.0.2-1. The root
// consumer build (dogfooding `education.cccp.slider`) must force the aligned
// pair, exactly like bakery-gradle's root build.
buildscript {
    configurations.all {
        resolutionStrategy {
            force("org.jetbrains.kotlin:kotlin-stdlib:2.5.0")
            force("org.jetbrains:annotations:26.0.2-1")
        }
    }
}

plugins {
    base
    alias(libs.plugins.slider)
    alias(libs.plugins.readme)
    // id("education.cccp.capsule")  // Temporarily removed to break circular dependency
}

// The root consumer is a dogfooding gate: `check` renders every deck through
// the slider plugin (embedded asciidoc-kernel converter + runtime), which is
// what the cross-borough `Check · slider` job exercises.
tasks.named("check") {
    group = "verification"
    description = "Dogfood: render every deck through the slider plugin."
    dependsOn("asciidoctorRevealJs")
}

repositories {
    mavenLocal()
    mavenCentral()
}

val slidesContextFile = file("slides-context.yml")
if (slidesContextFile.exists()) {
    logger.lifecycle("Using slides configuration: ${slidesContextFile.absolutePath}")
}
slider {
    if (slidesContextFile.exists()) {
        configPath = slidesContextFile.absolutePath
    }
    dashboard.set(true)
    deployRepo.set("https://github.com/pages-content/slides.git")
    deployBranch.set("main")
    deployUsername.set("cheroliv")
}

// ── Playwright visual test fixtures ──────────────────────────────────────────
// Pre-generates the two Reveal.js HTML decks consumed by the Playwright-jvm
// tests in slider-plugin. The root project renders through the embedded
// asciidoc-kernel converter and runtime (no JRuby gem install, no grolifant).
//
// Fixtures:
//   build/playwright-fixtures/ltr/capsule-feed-demo-en-deck.html  (LTR)
//   build/playwright-fixtures/rtl/capsule-feed-demo-ar-deck.html  (RTL)
//
// The RTL fixture requires setRightToLeft(true) which is activated by
// -Planguage=ar at the asciidoctorRevealJs task level. Since that flag is
// global (all decks), we run two passes and copy the relevant HTML into
// separate fixture directories.
//
// Run: ./gradlew generatePlaywrightFixtures
tasks.register<Copy>("copyPlaywrightLtrFixture") {
    group = "verification"
    description = "Copy LTR Reveal.js HTML fixture and assets for Playwright tests."
    dependsOn("asciidoctorRevealJs")
    from(layout.buildDirectory.dir("docs/asciidocRevealJs"))
    into(layout.buildDirectory.dir("playwright-fixtures/ltr"))
    mustRunAfter("asciidoctorRevealJs")
}

tasks.register<Exec>("generateRtlFixture") {
    group = "verification"
    description = "Run asciidoctorRevealJs with -Planguage=ar and copy the RTL fixture + assets."
    // Must run AFTER the LTR fixture is copied, because this task re-runs
    // asciidoctorRevealJs with -Planguage=ar which overwrites the shared
    // build/docs/asciidocRevealJs output with RTL-rendered HTML.
    mustRunAfter("copyPlaywrightLtrFixture")
    commandLine(
        "./gradlew", "asciidoctorRevealJs", "-Planguage=ar",
        "--no-daemon"
    )
    val rtlFixtureDir = layout.buildDirectory.dir("playwright-fixtures/rtl").get().asFile
    doLast {
        val sourceDir = layout.buildDirectory.dir("docs/asciidocRevealJs").get().asFile
        if (!sourceDir.exists()) error("asciidocRevealJs output not found: $sourceDir")
        rtlFixtureDir.deleteRecursively()
        sourceDir.copyRecursively(rtlFixtureDir, overwrite = true)
    }
    outputs.dir(rtlFixtureDir)
}

tasks.register("generatePlaywrightFixtures") {
    group = "verification"
    description = "Generate LTR + RTL Reveal.js HTML fixtures for Playwright visual tests."
    dependsOn("copyPlaywrightLtrFixture", "generateRtlFixture")
}
