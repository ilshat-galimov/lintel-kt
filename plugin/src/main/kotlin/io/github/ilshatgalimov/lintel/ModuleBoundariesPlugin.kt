package io.github.ilshatgalimov.lintel

import java.io.File
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.kotlin.dsl.register
import org.gradle.work.DisableCachingByDefault

/** Checks references between the modules of a build. One task sees all sources: packages can span modules. */
@DisableCachingByDefault(because = "Takes about a second; the report may hold absolute paths")
abstract class ModuleBoundariesTask : AnalyzerTask() {

    /** The rules; BOUNDARIES.md in the plugin's repository describes the format. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val rules: RegularFileProperty

    /** Gradle path to the project directory, relative to [root]. */
    @get:Input
    abstract val modules: MapProperty<String, String>

    @get:Internal
    abstract val root: DirectoryProperty

    @get:Internal
    override val extensions: Set<String> get() = setOf("java", "kt")

    override fun modeArguments(): List<String> {
        val list = File(temporaryDir, "modules.tsv")
        list.writeText(modules.get().toSortedMap().entries.joinToString("\n", postfix = "\n") { "${it.key}\t${it.value}" })
        return listOf(
            "boundaries", "--rules", rules.get().asFile.absolutePath, "--modules", list.absolutePath,
            "--root", root.get().asFile.absolutePath,
        )
    }
}

/** Registers `moduleBoundaries` in the root project for the main sources of all its subprojects. */
class ModuleBoundariesPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        require(target == target.rootProject) { "module-boundaries belongs in the root project, not in ${target.path}" }
        val directories = target.subprojects.associate { it.path to it.projectDir }
        target.tasks.register<ModuleBoundariesTask>("moduleBoundaries") {
            description = "Checks references between modules against the boundary rules."
            rules.convention(target.layout.projectDirectory.file("config/module-boundaries.yml"))
            root.set(target.projectDir)
            modules.set(directories.mapValues { it.value.relativeTo(target.projectDir).invariantSeparatorsPath })
            directories.values.forEach { source.from(target.fileTree(File(it, "src/main")) { include("**/*.java", "**/*.kt") }) }
        }
    }
}
