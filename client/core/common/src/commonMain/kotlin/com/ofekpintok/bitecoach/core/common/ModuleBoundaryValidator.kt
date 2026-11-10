package com.ofekpintok.bitecoach.core.common

public object ModuleBoundaryValidator {

    public fun validate(dependencies: Map<String, List<String>>): List<String> {
        val violations = mutableListOf<String>()
        for ((sourceModule, targets) in dependencies) {
            if (!sourceModule.startsWith(":feature:")) continue
            val sourceSegments = sourceModule.removePrefix(":feature:").split(":")
            val sourceFeature = sourceSegments.firstOrNull() ?: continue
            val sourceLayer = sourceSegments.getOrNull(1)
            for (target in targets) {
                if (target.startsWith(":feature:")) {
                    val targetSegments = target.removePrefix(":feature:").split(":")
                    val targetFeature = targetSegments.firstOrNull() ?: continue
                    val targetLayer = targetSegments.getOrNull(1)
                    if (targetFeature != sourceFeature && targetLayer != "api") {
                        violations += "$sourceModule -> $target (must only depend on :feature:$targetFeature:api)"
                    }
                }

                if (sourceLayer == "domain") {
                    val isForbidden = target.endsWith(":data") || target.contains(":data:") ||
                        target.endsWith(":presentation") || target.contains(":presentation:") ||
                        target.endsWith(":ui") || target.contains(":ui:")
                    if (isForbidden) {
                        violations += "$sourceModule -> $target (domain must not depend on data, presentation, or ui)"
                    }
                }

                if (sourceLayer == "ui") {
                    val isForbidden = target.endsWith(":data") || target.contains(":data:")
                    if (isForbidden) {
                        violations += "$sourceModule -> $target (ui must not depend on data)"
                    }
                }
            }
        }
        return violations
    }
}
