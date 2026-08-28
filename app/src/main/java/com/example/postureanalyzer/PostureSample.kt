package com.example.postureanalyzer

data class PostureSample(
    val timestamp: Long,
    val shoulderAngle: Double,
    val hipAngle: Double,
    val trunkAngle: Double,
    val headTilt: Double,
    val validFrames: Int,
    val label: String? = null
)
