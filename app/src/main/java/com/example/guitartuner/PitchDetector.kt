package com.example.guitartuner

import kotlin.math.abs

object PitchDetector {
    /**
     * YIN-based pitch detection. Returns frequency in Hz or null when no stable pitch.
     */
    fun detectFrequency(samples: ShortArray, sampleRate: Int): Double? {
        if (samples.size < 1024) return null

        val buffer = DoubleArray(samples.size) { i -> samples[i].toDouble() }
        val yinBufferSize = samples.size / 2
        val yin = DoubleArray(yinBufferSize)

        // Difference function.
        for (tau in 1 until yinBufferSize) {
            var sum = 0.0
            for (i in 0 until yinBufferSize) {
                val delta = buffer[i] - buffer[i + tau]
                sum += delta * delta
            }
            yin[tau] = sum
        }

        // Cumulative mean normalized difference.
        yin[0] = 1.0
        var runningSum = 0.0
        for (tau in 1 until yinBufferSize) {
            runningSum += yin[tau]
            yin[tau] = if (runningSum == 0.0) 1.0 else yin[tau] * tau / runningSum
        }

        val threshold = 0.15
        var tauEstimate = -1
        for (tau in 2 until yinBufferSize - 1) {
            if (yin[tau] < threshold && yin[tau] < yin[tau + 1]) {
                tauEstimate = tau
                break
            }
        }
        if (tauEstimate == -1) return null

        val betterTau = parabolicInterpolation(yin, tauEstimate)
        if (betterTau <= 0.0) return null

        val frequency = sampleRate / betterTau
        return if (frequency in 70.0..360.0) frequency else null
    }

    private fun parabolicInterpolation(yin: DoubleArray, tau: Int): Double {
        if (tau <= 0 || tau >= yin.lastIndex) return tau.toDouble()

        val x0 = tau - 1
        val x1 = tau
        val x2 = tau + 1

        val s0 = yin[x0]
        val s1 = yin[x1]
        val s2 = yin[x2]

        val denominator = 2 * (2 * s1 - s2 - s0)
        if (abs(denominator) < 1e-10) return tau.toDouble()

        return tau + (s2 - s0) / denominator
    }
}
