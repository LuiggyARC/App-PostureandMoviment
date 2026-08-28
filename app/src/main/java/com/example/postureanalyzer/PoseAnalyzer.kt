package com.example.postureanalyzer

import android.graphics.PointF
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions

class PoseAnalyzer(private val onPoseDetected: (List<PointF>, Int, Int, PostureMetrics) -> Unit) : ImageAnalysis.Analyzer {

    private val options = PoseDetectorOptions.Builder()
        .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
        .build()

    private val poseDetector = PoseDetection.getClient(options)
    private val extractor = PostureFeatureExtractor()
    
    private val shoulderSmoother = MetricSmoother(10)
    private val hipSmoother = MetricSmoother(10)
    private val trunkSmoother = MetricSmoother(10)
    private val headSmoother = MetricSmoother(10)

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val rotation = imageProxy.imageInfo.rotationDegrees
            val image = InputImage.fromMediaImage(mediaImage, rotation)
            
            poseDetector.process(image)
                .addOnSuccessListener { pose ->
                    val landmarks = pose.allPoseLandmarks
                    
                    if (landmarks.isEmpty()) {
                        clearSmoothers()
                    } else {
                        // 1. Rotacionar as coordenadas para o "espaço da tela"
                        val rotatedPoints = rotateLandmarks(landmarks, imageProxy.width, imageProxy.height, rotation)
                        
                        // 2. Extrair métricas usando os pontos já rotacionados
                        val rawMetrics = extractor.extract(pose, rotation, imageProxy.width, imageProxy.height)
                        
                        val smoothedMetrics = PostureMetrics(
                            shoulderAngle = shoulderSmoother.add(rawMetrics.shoulderAngle),
                            hipAngle = hipSmoother.add(rawMetrics.hipAngle),
                            trunkAngle = trunkSmoother.add(rawMetrics.trunkAngle),
                            headTilt = headSmoother.add(rawMetrics.headTilt),
                        )

                        if (rotation == 90 || rotation == 270) {
                            onPoseDetected(rotatedPoints, imageProxy.height, imageProxy.width, smoothedMetrics)
                        } else {
                            onPoseDetected(rotatedPoints, imageProxy.width, imageProxy.height, smoothedMetrics)
                        }
                    }
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }

    private fun rotateLandmarks(landmarks: List<PoseLandmark>, width: Int, height: Int, rotation: Int): List<PointF> {
        return landmarks.map { landmark ->
            val x = landmark.position.x
            val y = landmark.position.y
            
            when (rotation) {
                90 -> PointF(height - y, x)
                180 -> PointF(width - x, height - y)
                270 -> PointF(y, width - x)
                else -> PointF(x, y)
            }
        }
    }

    private fun clearSmoothers() {
        shoulderSmoother.clear()
        hipSmoother.clear()
        trunkSmoother.clear()
        headSmoother.clear()
    }
}
