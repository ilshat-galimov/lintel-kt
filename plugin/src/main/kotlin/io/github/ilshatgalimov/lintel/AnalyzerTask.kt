package io.github.ilshatgalimov.lintel

import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.IgnoreEmptyDirectories
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.SkipWhenEmpty
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault

private const val EXIT_CLEAN = 0
private const val EXIT_FINDINGS = 1

/** Runs the native analyzer over [source] and fails on findings. */
@DisableCachingByDefault(because = "Takes about a second; the report may hold absolute paths")
abstract class AnalyzerTask : DefaultTask() {

    @get:Inject
    internal abstract val execOperations: ExecOperations

    /** Another analyzer to run instead of the shipped one. */
    @get:InputFile
    @get:Optional
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val binary: RegularFileProperty

    @get:Input
    internal abstract val analyzerDigest: Property<String>

    /** Where the shipped analyzer is unpacked. */
    @get:Internal
    internal abstract val cacheDirectory: DirectoryProperty

    /** Files, and directories searched for files with one of [extensions]. */
    @get:InputFiles
    @get:SkipWhenEmpty
    @get:IgnoreEmptyDirectories
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val source: ConfigurableFileCollection

    /** Known findings: zero or one file. A file that does not exist counts as none. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val baseline: ConfigurableFileCollection

    /** Checkstyle XML. */
    @get:OutputFile
    abstract val report: RegularFileProperty

    init {
        group = "verification"
        analyzerDigest.convention(AnalyzerBinary().digest ?: "none")
        cacheDirectory.convention(project.layout.dir(project.provider { File(project.gradle.gradleUserHomeDir, "lintel") }))
        report.convention(project.layout.buildDirectory.file("reports/$name/$name.xml"))
    }

    /** The files to take from a directory in [source]; the analyzer reads every file it is given as source code. */
    @get:Internal
    protected abstract val extensions: Set<String>

    /** The arguments before the ones every mode shares. */
    protected abstract fun modeArguments(): List<String>

    internal fun arguments(sources: File): List<String> = buildList {
        addAll(modeArguments())
        baseline.files.firstOrNull { it.exists() }?.let { addAll(listOf("--baseline", it.absolutePath)) }
        addAll(listOf("--report", "xml:${report.get().asFile.absolutePath}"))
        add(sources.absolutePath)
    }

    @TaskAction
    fun analyze() {
        val executable = binary.asFile.orNull ?: AnalyzerBinary().unpack(cacheDirectory.get().asFile)
        val sources = File(temporaryDir, "sources.txt")
        sources.writeText(sourceFiles().map { it.absolutePath }.distinct().sorted().joinToString("\n", postfix = "\n"))
        val stdout = ByteArrayOutputStream()
        val stderr = ByteArrayOutputStream()
        val exit = execOperations.exec {
            commandLine(listOf(executable.absolutePath) + arguments(sources))
            standardOutput = stdout
            errorOutput = stderr
            isIgnoreExitValue = true
        }.exitValue
        checkResult(exit, stdout.toString(Charsets.UTF_8), stderr.toString(Charsets.UTF_8).trimEnd())
    }

    private fun sourceFiles(): List<File> = source.files.flatMap { file ->
        if (file.isDirectory) file.walk().filter { it.isFile && it.extension in extensions }.toList() else listOf(file)
    }

    private fun checkResult(exit: Int, stdout: String, stderr: String) {
        if (exit != EXIT_CLEAN && exit != EXIT_FINDINGS) {
            throw GradleException("There was a problem running the analyzer in $path (exit code $exit).\n$stderr")
        }
        val (summary, notes) = stderr.lines().filter { it.isNotEmpty() }.partition { it.endsWith(" unresolved") }
        summary.forEach(logger::info)
        notes.forEach(logger::warn)
        if (exit == EXIT_FINDINGS) {
            val findings = stdout.lines().filter { it.isNotBlank() }.map(::readableFinding)
            throw GradleException("Analysis failed: ${findings.size} issues in $path\n" + findings.joinToString("\n"))
        }
    }
}

/** `rule<TAB>path<TAB>line<TAB>message` as an IDE and a terminal can link it. */
internal fun readableFinding(line: String): String {
    val fields = line.split('\t', limit = 4)
    if (fields.size < 4) return line
    val (rule, path, row, message) = fields
    return "$path:$row: $message [$rule]"
}
