package com.example.postureanalyzer

import android.content.Context
import android.util.Log
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.nio.FloatBuffer
import java.util.Collections

class PostureClassifier(context: Context) {
    private val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val session: OrtSession

    init {
        val modelBytes = context.assets.open("posture_model.onnx").readBytes()
        session = env.createSession(modelBytes)
    }

    fun classify(metrics: PostureMetrics): String {
        val shoulder = metrics.shoulderAngle?.toFloat() ?: return "Aguardando..."
        val hip = metrics.hipAngle?.toFloat() ?: return "Aguardando..."
        val trunk = metrics.trunkAngle?.toFloat() ?: return "Aguardando..."
        val head = metrics.headTilt?.toFloat() ?: return "Aguardando..."

        val inputName = session.inputNames.iterator().next()
        
        // Log dos inputs para conferência
        Log.d("PostureClassifier", "Input -> S: $shoulder, H: $hip, T: $trunk, Head: $head")

        val floatData = floatArrayOf(shoulder, hip, trunk, head)
        val floatBuffer = FloatBuffer.wrap(floatData)
        
        val inputTensor = OnnxTensor.createTensor(env, floatBuffer, longArrayOf(1, 4))

        inputTensor.use {
            val results = session.run(Collections.singletonMap(inputName, inputTensor))
            results.use {
                val labelOutput = results[0].value
                
                // Log do output bruto para depuração
                Log.d("PostureClassifier", "Output Bruto: ${labelOutput?.let { it::class.java.simpleName }} = $labelOutput")

                return when (labelOutput) {
                    is Array<*> -> labelOutput[0].toString()
                    is LongArray -> {
                        val classIndex = labelOutput[0]
                        // Mapeamento Alfabético (Padrão Scikit-Learn)
                        when(classIndex) {
                            0L -> "inclinada_direita"
                            1L -> "inclinada_esquerda"
                            2L -> "neutra"
                            else -> "classe $classIndex"
                        }
                    }
                    is FloatArray -> {
                        // Caso o modelo retorne probabilidades, pegamos o maior índice
                        val maxIndex = labelOutput.indices.maxByOrNull { labelOutput[it] } ?: -1
                        "Prob Index: $maxIndex"
                    }
                    else -> labelOutput.toString()
                }
            }
        }
    }

    fun close() {
        session.close()
        env.close()
    }
}
