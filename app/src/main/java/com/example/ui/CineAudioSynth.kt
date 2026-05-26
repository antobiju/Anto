package com.example.ui

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.*
import kotlin.math.sin
import java.util.Random

class CineAudioSynth {
    private var synthJob: Job? = null
    private val sampleRate = 22050
    private var activePreset = "Silence"
    private var activeVolume = 0.5f

    @Suppress("DEPRECATION")
    fun start() {
        if (synthJob != null) return
        
        synthJob = CoroutineScope(Dispatchers.IO).launch {
            var track: AudioTrack? = null
            var useAudioTrack = false
            try {
                val minBufferSize = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBufferSize > 0) {
                    val trackInstance = AudioTrack(
                        AudioManager.STREAM_MUSIC,
                        sampleRate,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        minBufferSize.coerceAtLeast(4096),
                        AudioTrack.MODE_STREAM
                    )
                    if (trackInstance.state == AudioTrack.STATE_INITIALIZED) {
                        track = trackInstance
                        track.play()
                        useAudioTrack = true
                    } else {
                        Log.w("CineAudioSynth", "AudioTrack state not initialized, falling back to silent dummy synthesizer")
                        try { trackInstance.release() } catch (ignored: Exception) {}
                    }
                } else {
                    Log.w("CineAudioSynth", "Invalid minBufferSize: $minBufferSize. Falling back to silent dummy synthesizer")
                }
            } catch (e: Exception) {
                Log.e("CineAudioSynth", "Failed to initialize AudioTrack, using fallback mode", e)
                track = null
                useAudioTrack = false
            }

            try {
                if (useAudioTrack && track != null) {
                    val bufferSize = 1024
                    val buffer = ShortArray(bufferSize)
                    var frameCount = 0L
                    val random = Random()
                    
                    while (isActive) {
                        val preset = activePreset
                        val volume = activeVolume
                        
                        if (preset == "Silence" || volume <= 0.01f) {
                            buffer.fill(0)
                            delay(50)
                        } else {
                            if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                                delay(50)
                                continue
                            }

                            for (i in 0 until bufferSize) {
                                val time = frameCount / sampleRate.toDouble()
                                var sample = 0.0
                                
                                when (preset) {
                                    "Windy Soundscape" -> {
                                        val gust = 0.4 + 0.6 * sin(2.0 * Math.PI * time * 0.15)
                                        val noise = (random.nextDouble() * 2.0 - 1.0)
                                        sample = noise * gust * 0.25
                                    }
                                    "Eerie Tension" -> {
                                        val s1 = sin(2.0 * Math.PI * time * 55.0)
                                        val s2 = sin(2.0 * Math.PI * time * 56.2)
                                        sample = (s1 + s2) * 0.35
                                    }
                                    "Action Pulse" -> {
                                        val pulseFreq = 2.8 // ~170 bpm thrum
                                        val envelope = Math.max(0.0, 1.0 - ((time * pulseFreq) % 1.0) * 4.0)
                                        val wave = sin(2.0 * Math.PI * time * 75.0)
                                        val click = if (((time * pulseFreq) % 1.0) < 0.05) sin(2.0 * Math.PI * time * 1200.0) * 0.1 else 0.0
                                        sample = wave * envelope * 0.5 + click
                                    }
                                    "Cinematic Pad" -> {
                                        val o1 = sin(2.0 * Math.PI * time * 130.81)
                                        val o2 = sin(2.0 * Math.PI * time * 196.0)
                                        val o3 = sin(2.0 * Math.PI * time * 261.63)
                                        val o4 = sin(2.0 * Math.PI * time * 329.63)
                                        sample = (o1 + o2 * 0.8 + o3 * 0.6 + o4 * 0.5) * 0.20
                                    }
                                    "Deep Water Hum" -> {
                                        val sub = sin(2.0 * Math.PI * time * 42.0)
                                        val texture = sin(2.0 * Math.PI * time * 84.0) * 0.2
                                        sample = (sub + texture) * 0.6
                                    }
                                    "Dramatic Strings" -> {
                                        val baseFreq = 220.0
                                        val vibrato = 1.0 + 0.02 * sin(2.0 * Math.PI * time * 6.0)
                                        val freq = baseFreq * vibrato
                                        
                                        var saw = 0.0
                                        for (harmonic in 1..4) {
                                            saw += sin(2.0 * Math.PI * time * freq * harmonic) / harmonic
                                        }
                                        
                                        val minorFreq = 277.18 * vibrato
                                        var saw2 = 0.0
                                        for (harmonic in 1..3) {
                                            saw2 += sin(2.0 * Math.PI * time * minorFreq * harmonic) / harmonic
                                        }
                                        
                                        sample = (saw * 0.4 + saw2 * 0.25) * 0.25
                                    }
                                    else -> {
                                        sample = 0.0
                                    }
                                }
                                
                                val value = (sample * volume * Short.MAX_VALUE).toInt()
                                buffer[i] = value.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                                frameCount++
                            }
                            
                            val result = track.write(buffer, 0, bufferSize)
                            if (result <= 0) {
                                delay(40)
                            } else {
                                delay(10)
                            }
                        }
                    }
                } else {
                    // Fallback simulated mode
                    while (isActive) {
                        delay(100)
                    }
                }
            } catch (e: CancellationException) {
                // job canceled, handle cleanly
            } catch (e: Exception) {
                Log.e("CineAudioSynth", "Error inside AudioTrack synthesis: ", e)
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (e: Exception) {
                    // silent ignore on clean release
                }
            }
        }
    }

    fun setPreset(preset: String, volume: Float) {
        activePreset = preset
        activeVolume = volume
    }

    fun stop() {
        synthJob?.cancel()
        synthJob = null
    }
}
