package io.github.ilshatgalimov.bloodlint

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import org.gradle.api.GradleException

/** The analyzer of this machine's platform, shipped inside the plugin's jar. */
internal class AnalyzerBinary(private val platform: String = currentPlatform()) {

    /** Null when the plugin has no analyzer for this platform. */
    val digest: String? by lazy { resource("sha256")?.bufferedReader()?.use { it.readText() } }

    /** Unpacks the analyzer below [cache] once for each version of it. */
    fun unpack(cache: File): File {
        val digest = digest ?: throw GradleException("blood-lint has no analyzer for $platform")
        val target = File(cache, "$digest/blood-lint")
        if (target.exists()) return target
        target.parentFile.mkdirs()
        // Parallel tasks may unpack at the same time: each writes its own file and moves it into place.
        val part = File.createTempFile("blood-lint", ".part", target.parentFile)
        resource("blood-lint")!!.use { input -> part.outputStream().use { input.copyTo(it) } }
        part.setExecutable(true, false)
        Files.move(part.toPath(), target.toPath(), ATOMIC_MOVE)
        return target
    }

    private fun resource(name: String) = javaClass.getResourceAsStream("/blood-lint/$platform/$name")
}

internal fun currentPlatform(
    os: String = System.getProperty("os.name"),
    arch: String = System.getProperty("os.arch"),
): String {
    val system = if (os.startsWith("Mac")) "macos" else os.lowercase().substringBefore(' ')
    val processor = when (arch) {
        "aarch64" -> "arm64"
        "amd64" -> "x86_64"
        else -> arch
    }
    return "$system-$processor"
}
