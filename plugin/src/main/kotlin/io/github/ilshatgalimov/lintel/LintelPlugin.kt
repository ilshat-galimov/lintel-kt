package io.github.ilshatgalimov.lintel

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.FileCollection
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.SourceTask
import org.gradle.kotlin.dsl.register
import org.gradle.work.DisableCachingByDefault

/** Runs detekt's syntax rules over Kotlin sources. */
@DisableCachingByDefault(because = "Takes about a second; the report may hold absolute paths")
abstract class LintelTask : AnalyzerTask() {

    /** detekt config files, applied in order over detekt's defaults. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val config: ConfigurableFileCollection

    /** Whether [config] lies over detekt's defaults, or alone decides which rules run. */
    @get:Input
    abstract val buildUponDefaultConfig: Property<Boolean>

    @get:Internal
    override val extensions: Set<String> get() = setOf("kt", "kts")

    init {
        buildUponDefaultConfig.convention(true)
    }

    override fun modeArguments(): List<String> = buildList {
        // As in detekt: without any config file the defaults apply either way.
        val files = config.files.filter { it.exists() }
        if (files.isEmpty()) return@buildList
        addAll(listOf("--config", files.joinToString(",") { it.absolutePath }))
        if (!buildUponDefaultConfig.get()) add("--no-defaults")
    }
}

/** Registers `lintel`. With detekt in the project it takes the inputs of the `detekt` task. */
class LintelPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        val lint = target.tasks.register<LintelTask>("lintel") {
            description = "Runs detekt's syntax rules with a native analyzer."
        }
        target.pluginManager.withPlugin("io.gitlab.arturbosch.detekt") {
            val detekt = target.tasks.named("detekt")
            lint.configure {
                // Read by property name: detekt's classes may come from another class loader.
                // provider {} and not detekt.map {}, which would run `detekt` first and stop here when it fails.
                source.from(target.provider { (detekt.get() as SourceTask).source })
                config.from(target.provider { detekt.get().property("config") as FileCollection })
                buildUponDefaultConfig.set(target.provider { detekt.get().property("buildUponDefaultConfig") as Boolean })
                baseline.from(target.provider { listOfNotNull((detekt.get().property("baseline") as Provider<*>).orNull) })
            }
        }
    }
}
