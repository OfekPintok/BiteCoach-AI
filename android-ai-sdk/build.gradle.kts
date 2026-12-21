plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

subprojects {
    tasks.register("prepareKotlinBuildScriptModel") {
        // Compatibility stub for IDE Kotlin DSL script model sync in AGP 9+
    }
}