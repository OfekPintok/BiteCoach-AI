package com.ofekpintok.bitecoach.core.common

public object ModuleBoundaryValidator {

    public fun validate(dependencies: Map<String, List<String>>): List<String> {
        val violations = mutableListOf<String>()
        for ((sourceModule, targets) in dependencies) {
            if (!sourceModule.startsWith(":feature:")) continue
            val sourceSegments = sourceModule.removePrefix(":feature:").split(":")
            val sourceFeature = sourceSegments.firstOrNull() ?: continue
            for (target in targets) {
                if (!target.startsWith(":feature:")) continue
                val targetSegments = target.removePrefix(":feature:").split(":")
                val targetFeature = targetSegments.firstOrNull() ?: continue
                val targetLayer = targetSegments.getOrNull(1)
                if (targetFeature != sourceFeature && targetLayer != "api") {
                    violations += "$sourceModule -> $target (must only depend on :feature:$targetFeature:api)"
                }
            }
        }
        return violations
    }
}
