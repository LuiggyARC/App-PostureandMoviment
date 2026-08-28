package com.example.postureanalyzer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var viewFinder: PreviewView
    private lateinit var poseOverlay: PoseOverlayView
    private lateinit var instructionText: TextView
    private lateinit var measureButton: Button
    private lateinit var exportButton: Button
    private lateinit var labelGroup: RadioGroup
    private lateinit var cameraExecutor: ExecutorService

    private val postureMeasurement = PostureMeasurement()
    private lateinit var datasetManager: PostureDatasetManager
    private lateinit var postureClassifier: PostureClassifier
    
    private var isMeasuring = false
    private var isCountdownActive = false
    private var lastPersonDetected = false

    private val poseAnalyzer by lazy {
        PoseAnalyzer { points, width, height, metrics ->
            runOnUiThread {
                lastPersonDetected = points.isNotEmpty()
                poseOverlay.setResults(points, width, height, metrics)
                
                if (isMeasuring) {
                    postureMeasurement.add(metrics)
                    if (postureMeasurement.getCount() >= 30) {
                        finishMeasurement()
                    }
                }
                
                if (!lastPersonDetected) {
                    instructionText.text = "Posicione-se em frente à câmera"
                    measureButton.isEnabled = false
                } else if (!isMeasuring && !isCountdownActive) {
                    val aiResult = postureClassifier.classify(metrics)
                    instructionText.text = "IA: $aiResult"
                    measureButton.isEnabled = true
                }
            }
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted: Boolean ->
        if (isGranted) {
            startCamera()
        } else {
            Toast.makeText(this, "Permissão de câmera negada", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        datasetManager = PostureDatasetManager(this)
        postureClassifier = PostureClassifier(this)
        
        viewFinder = findViewById(R.id.viewFinder)
        poseOverlay = findViewById(R.id.poseOverlay)
        instructionText = findViewById(R.id.instructionText)
        measureButton = findViewById(R.id.measureButton)
        exportButton = findViewById(R.id.exportButton)
        labelGroup = findViewById(R.id.labelGroup)

        measureButton.setOnClickListener {
            startPostureMeasurement()
        }
        
        exportButton.setOnClickListener {
            val file = datasetManager.exportToCsv()
            Toast.makeText(this, "Dataset exportado: ${file.name}", Toast.LENGTH_LONG).show()
            Log.d(TAG, "CSV salvo em: ${file.absolutePath}")
        }

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }

        cameraExecutor = Executors.newSingleThreadExecutor()
    }

    private fun startPostureMeasurement() {
        if (!lastPersonDetected) {
            Toast.makeText(this, "Nenhuma pessoa detectada", Toast.LENGTH_SHORT).show()
            return
        }
        startCountdown()
    }

    private fun startCountdown() {
        isCountdownActive = true
        measureButton.isEnabled = false
        var secondsLeft = 3
        
        val handler = Handler(Looper.getMainLooper())
        val runnable = object : Runnable {
            override fun run() {
                if (secondsLeft > 0) {
                    instructionText.text = "Fique parado... $secondsLeft"
                    secondsLeft--
                    handler.postDelayed(this, 1000)
                } else {
                    instructionText.text = "Medindo..."
                    isMeasuring = true
                    isCountdownActive = false
                }
            }
        }
        handler.post(runnable)
    }

    private fun finishMeasurement() {
        isMeasuring = false
        val averageSample = postureMeasurement.getAverage()
        
        if (averageSample != null) {
            val selectedLabel = when (labelGroup.checkedRadioButtonId) {
                R.id.radioNeutra -> "neutra"
                R.id.radioEsquerda -> "inclinada_esquerda"
                R.id.radioDireita -> "inclinada_direita"
                else -> "indefinida"
            }
            
            val finalSample = averageSample.copy(label = selectedLabel)
            datasetManager.addSample(finalSample)
            
            val resultText = String.format(
                Locale.US,
                "Salvo: %s\nOmbros: %.1f° | Quadril: %.1f°",
                selectedLabel,
                finalSample.shoulderAngle,
                finalSample.hipAngle,
            )
            instructionText.text = resultText
            Log.d(TAG, "Amostra salva. Total: ${datasetManager.getSampleCount()}")
        }
        
        Handler(Looper.getMainLooper()).postDelayed({
            resetMeasurement()
        }, 3000)
    }

    private fun resetMeasurement() {
        isMeasuring = false
        isCountdownActive = false
        postureMeasurement.clear()
        measureButton.isEnabled = true
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener(
            {
                val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder()
                    .build()
                    .also {
                        it.surfaceProvider = viewFinder.surfaceProvider
                    }

                val imageAnalyzer = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(cameraExecutor, poseAnalyzer)
                    }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        this, cameraSelector, preview, imageAnalyzer
                    )
                } catch (exc: Exception) {
                    Log.e(TAG, "Falha ao iniciar a câmera", exc)
                }

            }, ContextCompat.getMainExecutor(this)
        )
    }

    private fun allPermissionsGranted() = ContextCompat.checkSelfPermission(
        baseContext, Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        postureClassifier.close()
    }

    companion object {
        private const val TAG = "PostureAnalyzer"
    }
}
