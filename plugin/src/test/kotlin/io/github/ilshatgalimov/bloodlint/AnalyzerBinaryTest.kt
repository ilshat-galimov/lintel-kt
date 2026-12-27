package io.github.ilshatgalimov.bloodlint

import java.io.File
import org.gradle.api.GradleException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir

class AnalyzerBinaryTest {

    @TempDir
    lateinit var cache: File

    @Test
    fun `names platforms as the build script does`() {
        assertEquals("macos-arm64", currentPlatform("Mac OS X", "aarch64"))
        assertEquals("linux-x86_64", currentPlatform("Linux", "amd64"))
        assertEquals("linux-arm64", currentPlatform("Linux", "aarch64"))
    }

    @Test
    fun `unpacks an executable once`() {
        val first = AnalyzerBinary().unpack(cache)
        val modified = first.lastModified()

        assertTrue(first.canExecute())
        assertEquals(first, AnalyzerBinary().unpack(cache))
        assertEquals(modified, first.lastModified())
        assertEquals(listOf("blood-lint"), first.parentFile.list()!!.toList())
    }

    @Test
    fun `an unsupported platform is named`() {
        val failure = assertThrows<GradleException> { AnalyzerBinary("plan9-mips").unpack(cache) }

        assertEquals("blood-lint has no analyzer for plan9-mips", failure.message)
    }
}
