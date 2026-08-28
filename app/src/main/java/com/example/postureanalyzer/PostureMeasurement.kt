package com.example.postureanalyzer

class PostureMeasurement {
    private val samples = mutableListOf<PostureMetrics>()

    fun add(metrics: PostureMetrics) {
        // Apenas adicionamos se todas as métricas forem válidas (não nulas)
        if (metrics.shoulderAngle != null &&
            metrics.hipAngle != null &&
            metrics.trunkAngle != null &&
            metrics.headTilt != null
        ) {
            samples.add(metrics)
        }
    }

    fun getAverage(): PostureSample? {
        if (samples.isEmpty()) return null

        val avgShoulder = samples.mapNotNull { it.shoulderAngle }.average()
        val avgHip = samples.mapNotNull { it.hipAngle }.average()
        val avgTrunk = samples.mapNotNull { it.trunkAngle }.average()
        val avgHead = samples.mapNotNull { it.headTilt }.average()

        return PostureSample(
            timestamp = System.currentTimeMillis(),
            shoulderAngle = avgShoulder,
            hipAngle = avgHip,
            trunkAngle = avgTrunk,
            headTilt = avgHead,
            validFrames = samples.size,
            label = null
        )
    }

    fun clear() {
        samples.clear()
    }

    fun getCount(): Int = samples.size
}
