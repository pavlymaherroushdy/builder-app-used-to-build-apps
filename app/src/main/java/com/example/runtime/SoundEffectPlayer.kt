package com.example.runtime

import android.media.MediaPlayer
import android.util.Log
import java.io.File

private const val TAG = "SoundEffectPlayer"

class SoundEffectPlayer {
    private var mediaPlayer: MediaPlayer? = null
    private var currentPath: String? = null

    fun play(filePath: String?, volume: Float, isMuted: Boolean) {
        if (isMuted || filePath.isNullOrBlank()) return
        val file = File(filePath)
        if (!file.exists()) {
            Log.w(TAG, "Audio file missing: $filePath")
            return
        }

        val clampedVol = volume.coerceIn(0f, 1f)
        try {
            if (currentPath == filePath && mediaPlayer != null) {
                mediaPlayer?.apply {
                    if (isPlaying) {
                        pause()
                    }
                    seekTo(0)
                    setVolume(clampedVol, clampedVol)
                    start()
                }
            } else {
                release()
                currentPath = filePath
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(filePath)
                    setVolume(clampedVol, clampedVol)
                    setOnPreparedListener { mp ->
                        mp.start()
                    }
                    setOnErrorListener { mp, what, extra ->
                        Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
                        mp.reset()
                        true
                    }
                    prepareAsync()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play sound effect", e)
            release()
        }
    }

    fun stop() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.pause()
                    it.seekTo(0)
                }
            }
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
            currentPath = null
        }
    }
}
