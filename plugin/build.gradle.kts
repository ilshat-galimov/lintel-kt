import java.security.MessageDigest

plugins {
    `kotlin-dsl`
    id("com.gradle.plugin-publish") version "2.0.0"
}

group = "io.github.ilshat-galimov"
version = providers.gradleProperty("releaseVersion").getOrElse("0.1.0-SNAPSHOT")

val platforms = listOf("macos-arm64", "linux-x86_64")

/** The analyzer binaries of `build.sh` and their digests, which are the tasks' up-to-date input. */
val nativeResources = tasks.register<Sync>("nativeResources") {
    from(rootProject.layout.projectDirectory.dir("out/native")) { include("*/blood-lint") }
    into(layout.buildDirectory.dir("native/blood-lint"))
    doLast {
        destinationDir.listFiles { f -> f.isDirectory }.orEmpty().forEach { dir ->
            val digest = MessageDigest.getInstance("SHA-256").digest(File(dir, "blood-lint").readBytes())
            File(dir, "sha256").writeText(digest.joinToString("") { "%02x".format(it) })
        }
    }
}

tasks.jar { from(rootProject.files("THIRD_PARTY.md", "third_party")) { into("META-INF/third-party") } }

sourceSets.main { resources.srcDir(nativeResources.map { it.destinationDir.parentFile }) }

val requireBinaries = tasks.register("requireBinaries") {
    val expected = platforms.map { rootProject.file("out/native/$it/blood-lint") }
    doLast {
        val missing = expected.filterNot { it.exists() }
        check(missing.isEmpty()) { "A release needs every platform's analyzer; missing: $missing" }
    }
}

tasks.matching { it.name == "publishPlugins" }.configureEach { dependsOn(requireBinaries) }

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test { useJUnitPlatform() }

gradlePlugin {
    website = "https://github.com/ilshat-galimov/blood-lint"
    vcsUrl = "https://github.com/ilshat-galimov/blood-lint"
    plugins {
        create("bloodLint") {
            id = "io.github.ilshat-galimov.blood-lint"
            implementationClass = "io.github.ilshatgalimov.bloodlint.BloodLintPlugin"
            displayName = "blood-lint"
            description = "Runs detekt's syntax rules with a native analyzer, using the sources, config and baseline of the detekt task."
            tags = listOf("kotlin", "static-analysis", "detekt")
        }
        create("moduleBoundaries") {
            id = "io.github.ilshat-galimov.module-boundaries"
            implementationClass = "io.github.ilshatgalimov.bloodlint.ModuleBoundariesPlugin"
            displayName = "Module boundaries"
            description = "Checks which modules Java and Kotlin sources refer to against a rules file, without compiling."
            tags = listOf("kotlin", "java", "architecture", "static-analysis")
        }
    }
}
