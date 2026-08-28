package com.example.postureanalyzer

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PostureDatasetManager(
    private val context: Context
) {

    private val samples = mutableListOf<PostureSample>()

    fun addSample(sample: PostureSample) {
        samples.add(sample)
    }

    fun getSamples(): List<PostureSample> {
        return samples.toList()
    }

    fun getSampleCount(): Int {
        return samples.size
    }

    fun clear() {
        samples.clear()
    }

    fun exportToCsv(): File {
        val formatter = SimpleDateFormat(
            "yyyyMMdd_HHmmss",
            Locale.getDefault()
        )

        val fileName = "posture_dataset_${formatter.format(Date())}.csv"

        val file = File(
            context.getExternalFilesDir(null),
            fileName
        )

        file.bufferedWriter().use { writer ->
            writer.write(
                "timestamp," +
                "shoulder_angle," +
                "hip_angle," +
                "trunk_angle," +
                "head_tilt," +
                "valid_frames," +
                "label"
            )
            writer.newLine()

            samples.forEach { sample ->
                writer.write(
                    "${sample.timestamp}," +
                    "${sample.shoulderAngle}," +
                    "${sample.hipAngle}," +
                    "${sample.trunkAngle}," +
                    "${sample.headTilt}," +
                    "${sample.validFrames}," +
                    (sample.label ?: "")
                )
                writer.newLine()
            }
        }

        return file
    }
}
