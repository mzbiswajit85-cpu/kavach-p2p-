package com.example.service

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import com.example.model.CallRecordingItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class CallRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentRecordingFile: File? = null
    private var recordingStartTime = 0L

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordings = MutableStateFlow<List<CallRecordingItem>>(emptyList())
    val recordings: StateFlow<List<CallRecordingItem>> = _recordings.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private val _playingId = MutableStateFlow<String?>(null)
    val playingId: StateFlow<String?> = _playingId.asStateFlow()

    init {
        loadRecordings()
    }

    private fun loadRecordings() {
        val dir = File(context.filesDir, "call_recordings")
        if (!dir.exists()) dir.mkdirs()
        val files = dir.listFiles { f -> f.extension == "m4a" } ?: emptyArray()
        val list = files.sortedByDescending { it.lastModified() }.map { file ->
            CallRecordingItem(
                id = file.name,
                peerName = file.name.substringBefore("_").ifEmpty { "P2P Peer" },
                durationSeconds = (file.length() / 16000L).coerceAtLeast(3L),
                timestamp = file.lastModified(),
                filePath = file.absolutePath
            )
        }
        _recordings.value = list
    }

    fun startRecording(peerName: String) {
        if (_isRecording.value) return
        try {
            val dir = File(context.filesDir, "call_recordings")
            if (!dir.exists()) dir.mkdirs()
            val fileName = "${peerName.filter { it.isLetterOrDigit() }}_${System.currentTimeMillis()}.m4a"
            val file = File(dir, fileName)
            currentRecordingFile = file

            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioEncodingBitRate(64000)
            rec.setAudioSamplingRate(16000)
            rec.setOutputFile(file.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            recordingStartTime = System.currentTimeMillis()
            _isRecording.value = true
        } catch (_: Exception) {
            _isRecording.value = false
            currentRecordingFile = null
        }
    }

    fun stopRecording(peerName: String): CallRecordingItem? {
        if (!_isRecording.value) return null
        var item: CallRecordingItem? = null
        try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            _isRecording.value = false

            val file = currentRecordingFile
            if (file != null && file.exists()) {
                val duration = ((System.currentTimeMillis() - recordingStartTime) / 1000).coerceAtLeast(1)
                item = CallRecordingItem(
                    id = file.name,
                    peerName = peerName,
                    durationSeconds = duration,
                    timestamp = System.currentTimeMillis(),
                    filePath = file.absolutePath
                )
                _recordings.value = listOf(item) + _recordings.value
                // also put a copy where the phone's File Manager / Music app can see it:
                // Music/Kavach/<name>.m4a   (the original stays in the app's own list)
                Thread {
                    try { MediaSaver.save(context, android.net.Uri.fromFile(file).toString(), file.name, "audio/mp4") } catch (_: Exception) {}
                }.start()
            }
        } catch (_: Exception) {
            _isRecording.value = false
        }
        currentRecordingFile = null
        return item
    }

    fun playRecording(item: CallRecordingItem) {
        stopPlayback()
        try {
            val player = MediaPlayer().apply {
                setDataSource(item.filePath)
                prepare()
                setOnCompletionListener {
                    _playingId.value = null
                }
                start()
            }
            mediaPlayer = player
            _playingId.value = item.id
        } catch (_: Exception) {
            _playingId.value = null
        }
    }

    fun stopPlayback() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        _playingId.value = null
    }
}
