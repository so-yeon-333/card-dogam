package com.team2.carddogam

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.util.Log
import androidx.annotation.RawRes

// Plays the short sounds in res/raw. Each sound gets its own player, released when it ends.
object SoundEffects {
    private const val TAG = "SoundEffects"

    // "Sonification" sounds follow the phone's system sound settings.
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    fun play(context: Context, @RawRes soundRes: Int) {
        val appContext = context.applicationContext
        val audioManager = appContext.getSystemService(AudioManager::class.java) ?: return
        val player = MediaPlayer.create(appContext, soundRes, attributes, audioManager.generateAudioSessionId())
        if (player == null) {
            Log.e(TAG, "Could not load sound $soundRes")
            return
        }
        player.setOnCompletionListener { it.release() }
        try {
            player.start()
        } catch (e: IllegalStateException) {
            Log.e(TAG, "Could not play sound $soundRes", e)
            player.release()
        }
    }
}
