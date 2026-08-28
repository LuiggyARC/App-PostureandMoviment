package com.example.postureanalyzer

import android.graphics.PointF
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseLandmark
import kotlin.math.atan2

data class PostureMetrics(
    val shoulderAngle: Double?,
    val hipAngle: Double?,
    val trunkAngle: Double?,
    val headTilt: Double?,
)

class PostureFeatureExtractor {

    fun extract(pose: Pose, rotation: Int, width: Int, height: Int): PostureMetrics {
        val leftShoulder = rotatePoint(pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER), rotation, width, height)
        val rightShoulder = rotatePoint(pose.getPoseLandmark(PoseLandmark.RIGHT_SHOULDER), rotation, width, height)
        val leftHip = rotatePoint(pose.getPoseLandmark(PoseLandmark.LEFT_HIP), rotation, width, height)
        val rightHip = rotatePoint(pose.getPoseLandmark(PoseLandmark.RIGHT_HIP), rotation, width, height)
        val leftEar = rotatePoint(pose.getPoseLandmark(PoseLandmark.LEFT_EAR), rotation, width, height)
        val rightEar = rotatePoint(pose.getPoseLandmark(PoseLandmark.RIGHT_EAR), rotation, width, height)

        // 1. Ângulo dos Ombros
        val shoulderAngle = if (leftShoulder != null && rightShoulder != null) {
            calculateAngle(leftShoulder, rightShoulder)
        } else null

        // 2. Ângulo do Quadril
        val hipAngle = if (leftHip != null && rightHip != null) {
            calculateAngle(leftHip, rightHip)
        } else null

        // 3. Inclinação do Tronco
        val trunkAngle = if (leftShoulder != null && rightShoulder != null && leftHip != null && rightHip != null) {
            val midShoulderX = (leftShoulder.x + rightShoulder.x) / 2
            val midShoulderY = (leftShoulder.y + rightShoulder.y) / 2
            val midHipX = (leftHip.x + rightHip.x) / 2
            val midHipY = (leftHip.y + rightHip.y) / 2
            
            val dy = (midShoulderY - midHipY).toDouble()
            val dx = (midShoulderX - midHipX).toDouble()
            // Em modo retrato, o tronco é vertical, então atan2 deve ser ~ -90 graus
            Math.toDegrees(atan2(dy, dx)) + 90.0
        } else null

        // 4. Inclinação da Cabeça
        val headTilt = if (leftEar != null && rightEar != null) {
            calculateAngle(leftEar, rightEar)
        } else null

        return PostureMetrics(shoulderAngle, hipAngle, trunkAngle, headTilt)
    }

    private fun rotatePoint(landmark: PoseLandmark?, rotation: Int, width: Int, height: Int): PointF? {
        if (landmark == null || landmark.inFrameLikelihood < 0.7f) return null
        val x = landmark.position.x
        val y = landmark.position.y
        
        return when (rotation) {
            90 -> PointF(height - y, x)
            180 -> PointF(width - x, height - y)
            270 -> PointF(y, width - x)
            else -> PointF(x, y)
        }
    }

    private fun calculateAngle(left: PointF, right: PointF): Double {
        val dy = (right.y - left.y).toDouble()
        val dx = (right.x - left.x).toDouble()
        return Math.toDegrees(atan2(dy, dx))
    }
}
