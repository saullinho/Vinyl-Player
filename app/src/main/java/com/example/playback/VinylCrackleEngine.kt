package com.example.playback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import java.util.concurrent.atomic.AtomicBoolean

class VinylCrackleEngine {

  companion object {
    private const val SAMPLE_RATE = 44100
    private const val BUFFER_SAMPLES = 1024
  }

  private val synthesizer = VinylCrackleSynthesizer(sampleRate = SAMPLE_RATE)
  private val running = AtomicBoolean(false)

  @Volatile var crackleEnabled: Boolean = true
  @Volatile var crackleIntensity: Float = 0.45f
  @Volatile var masterVolume: Float = 0.85f

  private var audioThread: Thread? = null
  private var audioTrack: AudioTrack? = null
  private val lock = Any()

  fun updateSettings(enabled: Boolean, intensity: Float, volume: Float, isPlaying: Boolean) {
    crackleEnabled = enabled
    crackleIntensity = intensity.coerceIn(0f, 1f)
    masterVolume = volume.coerceIn(0f, 1f)
    if (isPlaying && enabled) {
      start()
    } else {
      stop()
    }
  }

  fun start() {
    synchronized(lock) {
      if (running.get()) return
      running.set(true)
      synthesizer.resetSmoothGain()

      val minBufferBytes =
        AudioTrack.getMinBufferSize(
          SAMPLE_RATE,
          AudioFormat.CHANNEL_OUT_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(BUFFER_SAMPLES * 2 * 2)

      val track =
        AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build()
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setSampleRate(SAMPLE_RATE)
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setBufferSizeInBytes(minBufferBytes)
          .setTransferMode(AudioTrack.MODE_STREAM)
          .build()

      audioTrack = track
      track.play()

      val thread =
        Thread(
          {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            val buffer = ShortArray(BUFFER_SAMPLES)
            while (running.get()) {
              synthesizer.fillBuffer(
                output = buffer,
                length = BUFFER_SAMPLES,
                enabled = crackleEnabled,
                intensity = crackleIntensity,
                masterVolume = masterVolume,
              )
              val currentTrack = audioTrack ?: break
              val written = currentTrack.write(buffer, 0, BUFFER_SAMPLES)
              if (written < 0) {
                break
              }
            }
          },
          "VinylCrackleAudioThread",
        )
      audioThread = thread
      thread.start()
    }
  }

  fun stop() {
    val threadToJoin: Thread?
    synchronized(lock) {
      if (!running.getAndSet(false)) return
      threadToJoin = audioThread
      audioThread = null
      runCatching {
        audioTrack?.pause()
        audioTrack?.flush()
        audioTrack?.stop()
        audioTrack?.release()
      }
      audioTrack = null
    }
    runCatching { threadToJoin?.join(250) }
  }

  fun release() {
    stop()
  }
}
