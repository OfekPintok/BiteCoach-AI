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

        val projectRefRegex = Regex("""project\(\s*"([^"]+)"\s*\)""")
        val violations = mutableListOf<String>()

        featureDir.walkTopDown()
            .filter { it.name == "build.gradle.kts" }
            .forEach { buildFile ->
                val relativePath = buildFile.parentFile.relativeTo(root).invariantSeparatorsPath
                val sourceModule = ":" + relativePath.replace('/', ':')
                val sourceSegments = sourceModule.removePrefix(":feature:").split(":")
                val ownerFeature = sourceSegments.firstOrNull() ?: return@forEach
                val sourceLayer = sourceSegments.getOrNull(1)
                val text = buildFile.readText()
                projectRefRegex.findAll(text).forEach { match ->
                    val targetPath = match.groupValues[1]

                    if (targetPath.startsWith(":feature:")) {
                        val targetSegments = targetPath.removePrefix(":feature:").split(":")
                        val targetFeature = targetSegments.firstOrNull()
                        val targetLayer = targetSegments.getOrNull(1)
                        if (targetFeature != null && targetFeature != ownerFeature && targetLayer != "api") {
                            violations += "$sourceModule -> $targetPath (Cross-feature violation: features may only depend on :feature:<target>:api)"
                        }
                    }

                    if (sourceLayer == "domain") {
                        val isForbidden = targetPath.endsWith(":data") || targetPath.contains(":data:") ||
                            targetPath.endsWith(":presentation") || targetPath.contains(":presentation:") ||
                            targetPath.endsWith(":ui") || targetPath.contains(":ui:")
                        if (isForbidden) {
                            violations += "$sourceModule -> $targetPath (Domain layer violation: :feature:<name>:domain must not depend on :data, :presentation, or :ui)"
                        }
                    }

                    if (sourceLayer == "ui") {
                        val isForbidden = targetPath.endsWith(":data") || targetPath.contains(":data:")
                        if (isForbidden) {
                            violations += "$sourceModule -> $targetPath (UI layer violation: :feature:<name>:ui must not depend on :data)"
                        }
                    }
                }
            }

        if (violations.isNotEmpty()) {
            throw GradleException(
                "Feature module boundary violations found:\n" +
                    violations.distinct().joinToString("\n") { "  - $it" }
            )
        }
    }
}

val checkFeatureModuleBoundaries = tasks.register<CheckFeatureModuleBoundariesTask>("checkFeatureModuleBoundaries") {
    group = "verification"
    description = "Verifies that :feature:<A>:* only depends on :feature:<B>:api across features, and enforces domain/ui layer purity."
    rootDirPath.set(layout.projectDirectory.asFile.absolutePath)
}

val verifyArchitecture = tasks.register<Exec>("verifyArchitecture") {
    group = "verification"
    description = "Runs scripts/verify-architecture.sh to enforce architecture guardrails."
    val scriptFile = rootDir.parentFile.resolve("scripts/verify-architecture.sh")
    workingDir = rootDir.parentFile
    commandLine("bash", scriptFile.absolutePath)
}

if (tasks.findByName("check") == null) {
    tasks.register("check") {
        group = "verification"
        description = "Runs all verification tasks including architecture verification."
        dependsOn(checkFeatureModuleBoundaries)
        dependsOn(verifyArchitecture)
    }
}

tasks.matching { it.name == "check" }.configureEach {
    dependsOn(checkFeatureModuleBoundaries)
    dependsOn(verifyArchitecture)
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
        dependsOn(verifyArchitecture)
    }
}