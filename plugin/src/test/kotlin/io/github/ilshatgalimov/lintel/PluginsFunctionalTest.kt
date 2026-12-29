package io.github.ilshatgalimov.lintel

import java.io.File
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/** Real builds with the shipped analyzer. */
class PluginsFunctionalTest {

    @TempDir
    lateinit var projectDir: File

    private val boundaries = """plugins { id("io.github.ilshat-galimov.lintel-kt.boundaries") }"""

    @BeforeEach
    fun settings() {
        write("settings.gradle.kts", "pluginManagement { repositories { gradlePluginPortal() } }\nrootProject.name = \"sample\"\ninclude(\"a\", \"b\")\n")
        write(
            "config/module-boundaries.yml",
            "rules:\n  a-alone:\n    reason: a stands alone\n    from: [\":a\"]\n    denyModules: [\":b\"]\n",
        )
        write("b/src/main/java/p/Hidden.java", "package p;\npublic class Hidden {}\n")
    }

    @Test
    fun `moduleBoundaries passes, is up to date and reuses the configuration cache`() {
        write("build.gradle.kts", boundaries)
        write("a/src/main/kotlin/A.kt", "package q\nclass A\n")

        assertEquals(TaskOutcome.SUCCESS, run("moduleBoundaries").outcome("moduleBoundaries"))
        val again = run("moduleBoundaries")

        assertEquals(TaskOutcome.UP_TO_DATE, again.outcome("moduleBoundaries"))
        assertTrue("Reusing configuration cache" in again.output, again.output)
    }

    @Test
    fun `moduleBoundaries reports a forbidden reference until it is in the baseline`() {
        write("build.gradle.kts", "$boundaries\ntasks.moduleBoundaries { baseline.from(\"known.txt\") }\n")
        write("a/src/main/kotlin/A.kt", "package q\nimport p.Hidden\n")

        val failed = run("moduleBoundaries", fails = true)
        assertTrue("A.kt:2: :a must not use p.Hidden from :b: a stands alone [a-alone]" in failed.output, failed.output)

        write("known.txt", "a-alone\ta/src/main/kotlin/A.kt\tp.Hidden\n")
        assertEquals(TaskOutcome.SUCCESS, run("moduleBoundaries").outcome("moduleBoundaries"))

        write("a/src/main/kotlin/A.kt", "package q\n")
        val stale = run("moduleBoundaries")
        assertTrue("stale baseline entry" in stale.output, stale.output)
    }

    @Test
    fun `a broken rules file fails with the reason`() {
        write("build.gradle.kts", boundaries)
        write("config/module-boundaries.yml", "rules:\n  r:\n    reason: x\n    from: [\":typo\"]\n    denyModules: [\":b\"]\n")
        write("a/src/main/kotlin/A.kt", "package q\n")

        val failed = run("moduleBoundaries", fails = true)

        assertTrue("no module matches :typo" in failed.output, failed.output)
    }

    @Test
    fun `lintel takes detekt's sources, config and baseline and does not run detekt`() {
        write(
            "a/build.gradle.kts",
            """
            plugins {
                id("io.github.ilshat-galimov.lintel-kt")
                id("io.gitlab.arturbosch.detekt") version "1.23.4"
            }
            repositories { mavenCentral() }
            detekt { config.from("detekt.yml") }
            """.trimIndent(),
        )
        write("a/detekt.yml", "style:\n  MaxLineLength:\n    active: true\n    maxLineLength: 30\n")
        write("a/src/main/kotlin/A.kt", "package q\n\nval aLongLineThatIsOverTheLimit = 1\n")

        val failed = run(":a:lintel", fails = true)

        assertTrue("A.kt:3:" in failed.output && "[MaxLineLength]" in failed.output, failed.output)
        assertEquals(null, failed.task(":a:detekt"))

        run(":a:detektBaseline")
        assertEquals(TaskOutcome.SUCCESS, run(":a:lintel").task(":a:lintel")!!.outcome)
    }

    @Test
    fun `lintel works without detekt`() {
        write("a/build.gradle.kts", "plugins { id(\"io.github.ilshat-galimov.lintel-kt\") }\ntasks.lintel { source.from(fileTree(\"src\")) }\n")
        write("a/src/main/kotlin/A.kt", "package q\n\nfun f() {}\n")

        val failed = run(":a:lintel", fails = true)

        assertTrue("[EmptyFunctionBlock]" in failed.output, failed.output)
        assertFalse("There was a problem" in failed.output, failed.output)
    }

    @Test
    fun `lintel takes the Kotlin files of a directory`() {
        write("a/build.gradle.kts", "plugins { id(\"io.github.ilshat-galimov.lintel-kt\") }\ntasks.lintel { source.from(\"src/main/kotlin\") }\n")
        write("a/src/main/kotlin/q/A.kt", "package q\n\nfun f() {}\n")
        write("a/src/main/kotlin/q/J.java", "package q;\nclass J { int x = 12345; }\n")

        val failed = run(":a:lintel", fails = true)
        assertTrue("A.kt:3:" in failed.output && "[EmptyFunctionBlock]" in failed.output, failed.output)
        assertFalse("J.java" in failed.output, failed.output)

        write("a/src/main/kotlin/q/A.kt", "package q\n\nclass A\n")
        assertEquals(TaskOutcome.SUCCESS, run(":a:lintel").task(":a:lintel")!!.outcome)
        assertEquals(TaskOutcome.UP_TO_DATE, run(":a:lintel").task(":a:lintel")!!.outcome)
    }

    @Test
    fun `moduleBoundaries takes the Java and Kotlin files of a directory`() {
        write("build.gradle.kts", "$boundaries\ntasks.moduleBoundaries { source.setFrom(\"a/src/main\", \"b/src/main\") }\n")
        write("a/src/main/kotlin/A.kt", "package q\nimport p.Hidden\n")
        write("a/src/main/resources/notes.txt", "import p.Hidden\n")

        val failed = run("moduleBoundaries", fails = true)

        assertTrue("A.kt:2: :a must not use p.Hidden from :b" in failed.output, failed.output)
        assertFalse("notes.txt" in failed.output, failed.output)
    }

    private fun write(path: String, text: String) = File(projectDir, path).run {
        parentFile.mkdirs()
        writeText(text)
    }

    private fun BuildResult.outcome(task: String) = task(":$task")!!.outcome

    private fun run(task: String, fails: Boolean = false): BuildResult {
        val runner = GradleRunner.create().withProjectDir(projectDir).withPluginClasspath()
            .withArguments(task, "--configuration-cache", "--stacktrace")
        return if (fails) runner.buildAndFail() else runner.build()
    }
}
