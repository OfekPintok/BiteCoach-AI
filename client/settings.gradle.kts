try {
    val processEnvironmentClass = Class.forName("java.lang.ProcessEnvironment")
    val theEnvironmentField = processEnvironmentClass.getDeclaredField("theEnvironment")
    theEnvironmentField.isAccessible = true
    @Suppress("UNCHECKED_CAST")
    val env = theEnvironmentField.get(null) as? MutableMap<String, String>
    env?.remove("ANDROID_PREFS_ROOT")

    val theUnmodifiableEnvironmentField = processEnvironmentClass.getDeclaredField("theUnmodifiableEnvironment")
    theUnmodifiableEnvironmentField.isAccessible = true
    val unmodifiableEnv = theUnmodifiableEnvironmentField.get(null)
    if (unmodifiableEnv != null) {
        val mField = unmodifiableEnv.javaClass.getDeclaredField("m")
        mField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val m = mField.get(unmodifiableEnv) as? MutableMap<String, String>
        m?.remove("ANDROID_PREFS_ROOT")
    }
} catch (_: Exception) {
}

rootProject.name = "BiteCoachAI"

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

includeBuild("../android-ai-sdk") {
    dependencySubstitution {
        substitute(module("com.bitecoach:bitecoach-sdk")).using(project(":bitecoach-sdk"))
    }
}

include(":androidApp")
include(":shared")
include(":core:common")
include(":core:model")
include(":core:network")
include(":core:database")
include(":core:datastore")
include(":core:sync")
include(":core:ai-parser")
include(":core:designsystem")
include(":core:ui")
include(":core:navigation")
include(":core:testing")
include(":mock-backend")
include(":feature:onboarding:api")
include(":feature:onboarding:domain")
include(":feature:onboarding:data")
include(":feature:onboarding:presentation")
include(":feature:onboarding:ui")
include(":feature:auth:api")
include(":feature:auth:domain")
include(":feature:auth:data")
include(":feature:auth:presentation")
include(":feature:auth:ui")
include(":feature:profile:api")
include(":feature:profile:domain")
include(":feature:profile:data")
include(":feature:profile:presentation")
include(":feature:profile:ui")
include(":feature:feed:api")
include(":feature:feed:domain")
include(":feature:feed:data")
include(":feature:feed:presentation")
include(":feature:feed:ui")
include(":feature:suggestions:api")
include(":feature:suggestions:domain")
include(":feature:suggestions:data")
include(":feature:suggestions:presentation")
include(":feature:suggestions:ui")
include(":feature:history:api")
include(":feature:history:domain")
include(":feature:history:data")
include(":feature:history:presentation")
include(":feature:history:ui")
include(":feature:stats:api")
include(":feature:stats:domain")
include(":feature:stats:data")
include(":feature:stats:presentation")
include(":feature:stats:ui")
include(":feature:settings:api")
include(":feature:settings:domain")
include(":feature:settings:data")
include(":feature:settings:presentation")
include(":feature:settings:ui")