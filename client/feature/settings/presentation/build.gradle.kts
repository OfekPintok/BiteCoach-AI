import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
}

kotlin {
    explicitApi()
    iosArm64()
    iosSimulatorArm64()
    android {
        namespace = "com.ofekpintok.bitecoach.feature.settings.presentation"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        withHostTest {}
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":feature:settings:domain"))
            api(project(":feature:settings:api"))
            api(project(":feature:auth:api"))
            api(project(":feature:profile:api"))
            api(libs.kotlinx.datetime)
            implementation(project(":core:common"))
            implementation(project(":core:ui"))
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.koin.core)
            implementation(libs.koin.compose.viewmodel)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
            implementation(project(":core:testing"))
        }
    }
}
