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

include(":androidApp")
include(":shared")