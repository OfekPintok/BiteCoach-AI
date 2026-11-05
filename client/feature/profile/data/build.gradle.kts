import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    explicitApi()
    iosArm64()
    iosSimulatorArm64()
    android {
        namespace = "com.ofekpintok.bitecoach.feature.profile.data"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        withHostTest {}
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":feature:profile:domain"))
            api(project(":feature:profile:api"))
            implementation(project(":core:common"))
            implementation(project(":core:model"))
            implementation(project(":core:network"))
            implementation(project(":core:datastore"))
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.koin.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
            implementation(libs.ktor.client.mock)
            implementation(project(":core:testing"))
            implementation(project(":mock-backend"))
        }
    }
}
