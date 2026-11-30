package com.puzzlepocket.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.puzzlepocket.core.audio.Sfx
import com.puzzlepocket.core.audio.SoundSynth
import java.util.EnumMap

/**
 * Plays the app's synthesized sound effects (see [SoundSynth]); no audio files needed.
 * One static AudioTrack per effect, built once, replayed from the start on each call.
 */
class SoundPlayer(private val enabled: () -> Boolean) {
    private val tracks = EnumMap<Sfx, AudioTrack>(Sfx::class.java)
    private var released = false

    fun play(sfx: Sfx) {
        if (released || !enabled()) return
        try {
            val track = tracks.getOrPut(sfx) { build(sfx) }
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop()
            track.reloadStaticData()
            track.play()
        } catch (e: Exception) {
            // Audio is never worth a crash (for example no audio device on some emulators).
            Log.w("Sound", "Could not play $sfx", e)
        }
    }

    private fun build(sfx: Sfx): AudioTrack {
        val pcm = SoundSynth.render(sfx)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SoundSynth.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()
        track.write(pcm, 0, pcm.size)
        return track
    }

    fun release() {
        released = true
        tracks.values.forEach { runCatching { it.release() } }
        tracks.clear()
    }
}
