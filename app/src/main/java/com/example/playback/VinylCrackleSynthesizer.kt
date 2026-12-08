package com.example.playback

import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin real-time vinyl crackle & surface floor synthesizer.
 * Produces continuous warm filtered groove hiss plus occasional stochastic pops/ticks
 * without relying on any external audio files.
 */
class VinylCrackleSynthesizer(
  private val sampleRate: Int = 44100,
  private val random: Random = Random.Default,
) {
  private var b0 = 0f
  private var b1 = 0f
  private var b2 = 0f

  private var lpHiss = 0f
  private var hpPrevIn = 0f
  private var hpPrevOut = 0f

  private var popEnv = 0f
  private var popDecay = 0.96f
  private var popSign = 1f
  private var popResonator = 0f

  private var tickEnv = 0f
  private var tickSign = 1f

  private var revolutionPhase = 0f
  private val phaseStep = (2.0 * PI * (33.333 / 60.0) / sampleRate).toFloat()

  private var smoothedGain = 0f

  fun resetSmoothGain() {
    smoothedGain = 0f
  }

  fun fillBuffer(
    output: ShortArray,
    length: Int,
    enabled: Boolean,
    intensity: Float,
    masterVolume: Float,
  ) {
    val clampedIntensity = intensity.coerceIn(0f, 1f)
    val clampedMaster = masterVolume.coerceIn(0f, 1f)
    val targetGain = if (enabled && clampedIntensity > 0.001f) clampedIntensity * clampedMaster else 0f

    val popProbability = 0.00004f + clampedIntensity * 0.00022f
    val tickProbability = 0.00018f + clampedIntensity * 0.00095f

    for (i in 0 until length) {
      smoothedGain += (targetGain - smoothedGain) * 0.004f

      val white = random.nextFloat() * 2f - 1f

      b0 = 0.99765f * b0 + white * 0.0990460f
      b1 = 0.96300f * b1 + white * 0.2965164f
      b2 = 0.57000f * b2 + white * 1.0526913f
      val pink = (b0 + b1 + b2 + white * 0.1848f) * 0.12f

      lpHiss += 0.22f * (pink - lpHiss)

      revolutionPhase += phaseStep
      if (revolutionPhase > (2.0 * PI).toFloat()) {
        revolutionPhase -= (2.0 * PI).toFloat()
      }
      val revMod = 0.88f + 0.12f * sin(revolutionPhase)

      if (popEnv < 0.01f && random.nextFloat() < popProbability) {
        popEnv = 0.35f + random.nextFloat() * 0.65f
        popDecay = 0.945f + random.nextFloat() * 0.038f
        popSign = if (random.nextBoolean()) 1f else -1f
      }

      if (tickEnv < 0.005f && random.nextFloat() < tickProbability) {
        tickEnv = 0.12f + random.nextFloat() * 0.28f
        tickSign = if (random.nextBoolean()) 1f else -1f
      }

      val popImpulse = popEnv * popSign * (0.65f + 0.35f * white)
      popResonator = 0.55f * popResonator + 0.45f * popImpulse
      val popComponent = (popImpulse - popResonator * 0.4f) * 0.38f
      popEnv *= popDecay

      val tickComponent = tickEnv * tickSign * 0.18f
      tickEnv *= 0.86f

      val hissComponent = lpHiss * revMod * (0.045f + 0.085f * clampedIntensity)
      val raw = (hissComponent + popComponent + tickComponent) * smoothedGain

      val hpOut = 0.996f * (hpPrevOut + raw - hpPrevIn)
      hpPrevIn = raw
      hpPrevOut = hpOut

      val limited = hpOut.coerceIn(-0.98f, 0.98f)
      output[i] = (limited * Short.MAX_VALUE).toInt().toShort()
    }
  }
}
