package com.example.guitartuner

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import kotlin.concurrent.thread
import kotlin.math.log2

class MainActivity : AppCompatActivity() {

    private lateinit var noteView: TextView
    private lateinit var freqView: TextView
    private lateinit var centsView: TextView
    private lateinit var stateView: TextView

    @Volatile
    private var running = false

    private var worker: Thread? = null

    private val requestPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening() else showMessage("需要麦克风权限")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        noteView = findViewById(R.id.noteValue)
        freqView = findViewById(R.id.frequencyValue)
        centsView = findViewById(R.id.centsValue)
        stateView = findViewById(R.id.stateValue)
    }

    override fun onResume() {
        super.onResume()
        ensurePermissionAndStart()
    }

    override fun onPause() {
        super.onPause()
        stopListening()
    }

    private fun ensurePermissionAndStart() {
        val hasPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            startListening()
        } else {
            requestPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startListening() {
        if (running) return

        val sampleRate = 44_100
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) {
            showMessage("音频初始化失败")
            return
        }

        val record = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuffer * 2
        )

        running = true
        worker = thread(start = true) {
            val input = ShortArray(4096)
            try {
                record.startRecording()
                runOnUiThread { showMessage("请拨动任意琴弦") }

                while (running) {
                    val read = record.read(input, 0, input.size)
                    if (read <= 0) continue

                    val frame = input.copyOf(read)
                    val freq = PitchDetector.detectFrequency(frame, sampleRate)

                    if (freq == null) {
                        runOnUiThread {
                            stateView.text = "状态：未检测到稳定音高"
                        }
                        continue
                    }

                    val nearest = GuitarTuning.nearestString(freq)
                    val cents = 1200 * log2(freq / nearest.frequency)
                    val hint = when {
                        cents > 5 -> "偏高，请稍微拧松"
                        cents < -5 -> "偏低，请稍微拧紧"
                        else -> "音准很好 ✅"
                    }

                    runOnUiThread {
                        noteView.text = nearest.name
                        freqView.text = String.format("%.2f Hz", freq)
                        centsView.text = String.format("%+.1f cents", cents)
                        stateView.text = "状态：$hint"
                    }
                }
            } catch (_: SecurityException) {
                runOnUiThread { showMessage("缺少录音权限") }
            } catch (_: IllegalStateException) {
                runOnUiThread { showMessage("麦克风启动失败") }
            } finally {
                try {
                    record.stop()
                } catch (_: Exception) {
                    // Ignore.
                }
                record.release()
            }
        }
    }

    private fun stopListening() {
        running = false
        worker?.join(300)
        worker = null
    }

    private fun showMessage(message: String) {
        stateView.text = "状态：$message"
    }
}
