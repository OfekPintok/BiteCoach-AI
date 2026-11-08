plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
}

abstract class CheckFeatureModuleBoundariesTask : DefaultTask() {
    @get:Input
    abstract val rootDirPath: Property<String>

    @TaskAction
    fun checkBoundaries() {
        val root = File(rootDirPath.get())
        val featureDir = File(root, "feature")
        if (!featureDir.exists()) return

        val projectRefRegex = Regex("""project\(\s*"(:feature:[^"]+)"\s*\)""")
        val violations = mutableListOf<String>()

        featureDir.walkTopDown()
            .filter { it.name == "build.gradle.kts" }
            .forEach { buildFile ->
                val relativePath = buildFile.parentFile.relativeTo(root).invariantSeparatorsPath
                val sourceModule = ":" + relativePath.replace('/', ':')
                val sourceSegments = sourceModule.removePrefix(":feature:").split(":")
                val ownerFeature = sourceSegments.firstOrNull() ?: return@forEach
                val text = buildFile.readText()
                projectRefRegex.findAll(text).forEach { match ->
                    val targetPath = match.groupValues[1]
                    val targetSegments = targetPath.removePrefix(":feature:").split(":")
                    val targetFeature = targetSegments.firstOrNull()
                    val targetLayer = targetSegments.getOrNull(1)
                    if (targetFeature != null && targetFeature != ownerFeature && targetLayer != "api") {
                        violations += "$sourceModule -> $targetPath (must only depend on :feature:$targetFeature:api)"
                    }
                }
            }

        if (violations.isNotEmpty()) {
            throw GradleException(
                "Cross-feature module boundary violations found:\n" +
                    violations.distinct().joinToString("\n") { "  - $it" }
            )
        }
    }
}

val checkFeatureModuleBoundaries = tasks.register<CheckFeatureModuleBoundariesTask>("checkFeatureModuleBoundaries") {
    group = "verification"
    description = "Verifies that :feature:<A>:* only depends on :feature:<B>:api across features."
    rootDirPath.set(layout.projectDirectory.asFile.absolutePath)
}

subprojects {
    configurations.matching { it.name.contains("HostTest", ignoreCase = true) }.configureEach {
        resolutionStrategy.dependencySubstitution {
            substitute(module("androidx.sqlite:sqlite-bundled-android"))
                .using(module("androidx.sqlite:sqlite-bundled-jvm:2.5.0"))
        }
    }
    tasks.matching {
        it.name.contains("IosSimulatorArm64", ignoreCase = true) ||
            it.name.contains("IosArm64", ignoreCase = true)
    }.configureEach {
        onlyIf { false }
    }
    tasks.matching { it.name == "check" }.configureEach {
        dependsOn(checkFeatureModuleBoundaries)
    }
}