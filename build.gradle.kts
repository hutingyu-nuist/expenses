import io.gitlab.arturbosch.detekt.Detekt
import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.detekt)
    application
    jacoco
}

group = "ie.setu"
version = "1.0.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.clikt)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

kotlin {
    jvmToolchain(17)

    compilerOptions {
        // Every warning is a decision the author has not made yet.
        allWarningsAsErrors.set(true)
    }
}

application {
    applicationName = "expenses"
    mainClass.set("ie.setu.expenses.MainKt")
}

// Dependency locking: every resolved version is written to gradle.lockfile and
// committed, so a clean clone resolves exactly the versions that were tested.
dependencyLocking {
    lockAllConfigurations()
}

tasks.test {
    useJUnitPlatform()
    finalizedBy(tasks.jacocoTestReport)
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }
}

/*
 * `MainKt` is excluded from coverage, and the reason is written here rather than
 * left implicit: its only statement hands the argument array to Clikt, which
 * calls `exitProcess` on a usage error. A test that covered it would have to
 * terminate the test JVM to pass, so the line is covered by running the
 * application, not by the suite. Everything it wires together is tested
 * directly.
 */
val coverageExclusions = listOf("ie/setu/expenses/MainKt.class")

tasks.withType<JacocoReport>().configureEach {
    classDirectories.setFrom(
        files(classDirectories.files.map { dir ->
            fileTree(dir) { exclude(coverageExclusions) }
        }),
    )
}

tasks.withType<JacocoCoverageVerification>().configureEach {
    classDirectories.setFrom(
        files(classDirectories.files.map { dir ->
            fileTree(dir) { exclude(coverageExclusions) }
        }),
    )
}

// The coverage gate is part of `check`, so a pull request that adds code without
// tests fails the build rather than relying on anyone noticing the report.
// 80% is a floor, not a target: the remaining lines are mostly command output.
tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.test)
    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}

tasks.check {
    dependsOn(tasks.jacocoTestCoverageVerification)
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(files("config/detekt/detekt.yml"))
}

tasks.withType<Detekt>().configureEach {
    jvmTarget = "17"
    parallel = true
    reports {
        html.required.set(true)
        sarif.required.set(true)
        txt.required.set(true)
    }
}

// A single runnable artefact, used for the live demonstration.
tasks.register<Jar>("fatJar") {
    group = "build"
    description = "Builds one runnable jar containing the runtime dependencies."
    archiveClassifier = "all"
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    manifest {
        attributes["Main-Class"] = "ie.setu.expenses.MainKt"
    }
    from(sourceSets.main.get().output)
    dependsOn(configurations.runtimeClasspath)
    from({
        configurations.runtimeClasspath.get()
            .filter { it.name.endsWith(".jar") }
            .map { zipTree(it) }
    })
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "META-INF/versions/**/module-info.class")
}

// `build` produces the artefact the demonstration runs, so the two can never drift apart.
tasks.build {
    dependsOn(tasks.named("fatJar"))
}
