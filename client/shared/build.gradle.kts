import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }
    android {
        namespace = "com.ofekpintok.bitecoach.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
        }
        commonMain.dependencies {
            api(project(":core:common"))
            api(project(":core:model"))
            api(project(":core:network"))
            api(project(":core:database"))
            api(project(":core:datastore"))
            api(project(":core:sync"))
            api(project(":core:ai-parser"))
            api(project(":core:designsystem"))
            api(project(":core:ui"))
            api(project(":core:navigation"))
            api(project(":feature:profile:api"))
            api(project(":feature:onboarding:api"))
            api(project(":feature:auth:api"))
            api(project(":feature:feed:api"))
            api(project(":feature:suggestions:api"))
            api(project(":feature:history:api"))
            api(project(":feature:stats:api"))
            api(project(":feature:settings:api"))
            implementation(project(":feature:profile:data"))
            implementation(project(":feature:profile:presentation"))
            implementation(project(":feature:profile:ui"))
            implementation(project(":feature:onboarding:data"))
            implementation(project(":feature:onboarding:presentation"))
            implementation(project(":feature:onboarding:ui"))
            implementation(project(":feature:auth:data"))
            implementation(project(":feature:auth:presentation"))
            implementation(project(":feature:auth:ui"))
            implementation(project(":feature:feed:data"))
            implementation(project(":feature:feed:presentation"))
            implementation(project(":feature:feed:ui"))
            implementation(project(":feature:suggestions:data"))
            implementation(project(":feature:suggestions:presentation"))
            implementation(project(":feature:suggestions:ui"))
            implementation(project(":feature:history:data"))
            implementation(project(":feature:history:presentation"))
            implementation(project(":feature:history:ui"))
            implementation(project(":feature:stats:data"))
            implementation(project(":feature:stats:presentation"))
            implementation(project(":feature:stats:ui"))
            implementation(project(":feature:settings:data"))
            implementation(project(":feature:settings:presentation"))
            implementation(project(":feature:settings:ui"))

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            api(libs.koin.core)
            implementation(libs.koin.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.testRunner)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}