package com.example

import com.example.playback.VinylCrackleSynthesizer
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VinylCrackleSynthesizerTest {

  @Test
  fun `synthesizer outputs silence when disabled`() {
    val synth = VinylCrackleSynthesizer(random = Random(42))
    val buffer = ShortArray(1024)
    synth.fillBuffer(
      output = buffer,
      length = buffer.size,
      enabled = false,
      intensity = 0.8f,
      masterVolume = 1.0f,
    )
    assertEquals(0, buffer.maxOf { abs(it.toInt()) })
  }

  @Test
  fun `synthesizer produces non-zero analog hiss and crackle when enabled`() {
    val synth = VinylCrackleSynthesizer(random = Random(42))
    val buffer = ShortArray(4096)
    synth.fillBuffer(
      output = buffer,
      length = buffer.size,
      enabled = true,
      intensity = 0.7f,
      masterVolume = 1.0f,
    )
    val peak = buffer.maxOf { abs(it.toInt()) }
    assertTrue("Expected audible crackle waveform, peak=$peak", peak > 50)
  }
}
