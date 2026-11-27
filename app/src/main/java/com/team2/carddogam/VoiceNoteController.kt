package com.team2.carddogam

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import com.team2.carddogam.data.VoiceNoteFiles
import kotlinx.coroutines.CancellationException

// Records and plays one voice note per card. Only one of the two runs at a time.
// onChange is called whenever mode or hasNote changes, so the screen can update.
class VoiceNoteController(
    context: Context,
    cardId: String,
    private val onChange: () -> Unit
) {
    enum class Mode { IDLE, RECORDING, PLAYING }

    private val appContext = context.applicationContext
    private val noteFile = VoiceNoteFiles.noteFile(appContext.filesDir, cardId)
    private val tempFile = VoiceNoteFiles.tempFile(appContext.filesDir, cardId)

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null

    var mode = Mode.IDLE
        private set

    val hasNote: Boolean
        get() = noteFile.exists()

    // Returns false when the microphone could not be started.
    fun startRecording(): Boolean {
        if (mode != Mode.IDLE) return false
        tempFile.parentFile?.mkdirs()

        val newRecorder = createRecorder()
        try {
            newRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            newRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            newRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            newRecorder.setAudioSamplingRate(SAMPLE_RATE)
            newRecorder.setAudioEncodingBitRate(BIT_RATE)
            newRecorder.setMaxDuration(MAX_DURATION_MS)
            newRecorder.setOutputFile(tempFile.absolutePath)
            newRecorder.setOnInfoListener { _, what, _ ->
                if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                    stopRecording()
                }
            }
            newRecorder.prepare()
            newRecorder.start()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Could not start recording", e)
            newRecorder.release()
            tempFile.delete()
            return false
        }
        recorder = newRecorder
        mode = Mode.RECORDING
        onChange()
        return true
    }

    // Returns true when the new note was saved. When it was too short or failed, the old note is kept.
    fun stopRecording(): Boolean {
        val currentRecorder = recorder ?: return false
        recorder = null
        mode = Mode.IDLE

        var saved = try {
            currentRecorder.stop()
            true
        } catch (e: RuntimeException) {
            // stop() throws when almost nothing was recorded.
            Log.e(TAG, "Recording was too short or failed", e)
            false
        } finally {
            currentRecorder.release()
        }
        if (saved) {
            saved = tempFile.renameTo(noteFile)
            if (!saved) Log.e(TAG, "Could not save the voice note to $noteFile")
        }
        if (!saved) tempFile.delete()
        onChange()
        return saved
    }

    // Returns false when there is no note or it could not be played.
    fun play(): Boolean {
        if (mode != Mode.IDLE || !hasNote) return false

        val newPlayer = MediaPlayer()
        try {
            newPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            newPlayer.setDataSource(noteFile.absolutePath)
            newPlayer.setOnCompletionListener { stopPlaying() }
            newPlayer.prepare()
            newPlayer.start()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Could not play the voice note", e)
            newPlayer.release()
            return false
        }
        player = newPlayer
        mode = Mode.PLAYING
        onChange()
        return true
    }

    fun stopPlaying() {
        val currentPlayer = player ?: return
        player = null
        mode = Mode.IDLE
        try {
            currentPlayer.stop()
        } catch (e: IllegalStateException) {
            Log.e(TAG, "Player was not playing", e)
        }
        currentPlayer.release()
        onChange()
    }

    // Saves a recording in progress and stops playback, e.g. when the screen is left.
    fun stopAll() {
        stopRecording()
        stopPlaying()
    }

    private fun createRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(appContext)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
    }

    companion object {
        private const val TAG = "VoiceNoteController"
        private const val SAMPLE_RATE = 44_100
        private const val BIT_RATE = 96_000

        // One minute is plenty for a note about a card.
        private const val MAX_DURATION_MS = 60_000
    }
}
