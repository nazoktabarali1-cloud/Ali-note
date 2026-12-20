package com.note.app.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File
import java.util.UUID

class VoiceRecorderManager(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var currentOutputFile: File? = null
    private var currentPlayingPath: String? = null

    private val audioDir: File
        get() = File(context.filesDir, "voice_notes").apply {
            if (!exists()) mkdirs()
        }

    fun startRecording(): String? {
        stopPlayback()
        stopRecording()

        val outputFile = File(audioDir, "note_${UUID.randomUUID()}.m4a")
        return try {
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96000)
                setAudioSamplingRate(44100)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            currentOutputFile = outputFile
            outputFile.absolutePath
        } catch (_: Exception) {
            outputFile.delete()
            recorder = null
            currentOutputFile = null
            null
        }
    }

    fun stopRecording(): String? {
        val path = currentOutputFile?.absolutePath
        return try {
            recorder?.apply {
                stop()
                release()
            }
            recorder = null
            currentOutputFile = null
            if (path != null && File(path).exists() && File(path).length() > 0L) {
                path
            } else {
                null
            }
        } catch (_: Exception) {
            recorder?.release()
            recorder = null
            currentOutputFile?.delete()
            currentOutputFile = null
            null
        }
    }

    fun togglePlayback(path: String, onFinished: () -> Unit): Boolean {
        if (currentPlayingPath == path && player?.isPlaying == true) {
            stopPlayback()
            return false
        }

        stopPlayback()
        val file = File(path)
        if (!file.exists()) {
            onFinished()
            return false
        }

        return try {
            val mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stopPlayback()
                    onFinished()
                }
                prepare()
                start()
            }
            player = mediaPlayer
            currentPlayingPath = path
            true
        } catch (_: Exception) {
            stopPlayback()
            onFinished()
            false
        }
    }

    fun stopPlayback() {
        try {
            player?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (_: Exception) {
            // Ignore release errors
        } finally {
            player = null
            currentPlayingPath = null
        }
    }

    fun deleteAudioFile(path: String?) {
        if (path.isNullOrBlank()) return
        if (currentPlayingPath == path) stopPlayback()
        try {
            File(path).delete()
        } catch (_: Exception) {
            // Ignore delete errors
        }
    }

    fun releaseAll() {
        stopRecording()
        stopPlayback()
    }
}
