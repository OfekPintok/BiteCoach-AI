package com.ofekpintok.bitecoach.mockbackend

public data class ChaosConfig(
    val latencyMs: Long = 0L,
    val failureRate: Double = 0.0,
    val forcedHttpCode: Int? = null,
    val randomSeed: Long = 42L
) {
    init {
        require(latencyMs >= 0L) { "latencyMs must be non-negative" }
        require(failureRate in 0.0..1.0) { "failureRate must be in [0.0, 1.0]" }
    }
}
