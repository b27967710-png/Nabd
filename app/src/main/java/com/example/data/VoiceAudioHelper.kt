package com.example.data

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

data class RecordedVoiceClip(val path: String, val durationSec: Long)

class VoiceAudioHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L

    private var player: MediaPlayer? = null
    private var playingPath: String? = null

    fun startRecording(): Boolean {
        return try {
            stopRecordingAndDiscard()
            val dir = File(context.filesDir, "voice_notes").apply { mkdirs() }
            val file = File(dir, "note_${System.currentTimeMillis()}.m4a")
            currentFile = file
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
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(96000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            startTimeMs = System.currentTimeMillis()
            true
        } catch (e: Exception) {
            Log.w("VoiceAudio", "Failed to start recording: ${e.message}", e)
            stopRecordingAndDiscard()
            false
        }
    }

    fun stopRecordingAndSave(): RecordedVoiceClip? {
        val file = currentFile ?: return null
        val durationSec = ((System.currentTimeMillis() - startTimeMs) / 1000L).coerceAtLeast(1L)
        return try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            currentFile = null
            if (file.exists() && file.length() > 0L) {
                RecordedVoiceClip(path = file.absolutePath, durationSec = durationSec)
            } else null
        } catch (e: Exception) {
            Log.w("VoiceAudio", "Failed to stop recording: ${e.message}", e)
            stopRecordingAndDiscard()
            null
        }
    }

    fun stopRecordingAndDiscard() {
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        currentFile?.delete()
        currentFile = null
    }

    fun togglePlayback(path: String, onFinished: () -> Unit): Boolean {
        if (playingPath == path && player?.isPlaying == true) {
            stopPlayback()
            return false
        }
        stopPlayback()
        val file = File(path)
        if (!file.exists()) return false
        return try {
            val mp = MediaPlayer().apply {
                setDataSource(path)
                setOnCompletionListener {
                    stopPlayback()
                    onFinished()
                }
                prepare()
                start()
            }
            player = mp
            playingPath = path
            true
        } catch (e: Exception) {
            Log.w("VoiceAudio", "Failed to play voice note: ${e.message}", e)
            stopPlayback()
            false
        }
    }

    fun stopPlayback() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
        playingPath = null
    }

    fun release() {
        stopRecordingAndDiscard()
        stopPlayback()
    }
}
