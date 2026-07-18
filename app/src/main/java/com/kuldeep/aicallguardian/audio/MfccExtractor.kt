package com.kuldeep.aicallguardian.audio

import android.util.Log
import kotlin.math.*

/**
 * MfccExtractor — Pure Kotlin Implementation
 *
 * Ports the mlvanguards fraud-audio-detection MFCC pipeline:
 *   - notebooks/audio_features.py  lines 45-92 (librosa.mfcc n_mfcc=13)
 *   - src/preprocessing/audio_preprocess.py (mean normalisation + z-score)
 *
 * Parameters:
 *   nMfcc      = 13  (matching librosa)
 *   melFilters = 40
 *   sampleRate = 16000 Hz
 *   frameSize  = 512 samples (32ms)
 *   hopSize    = 256 (50% overlap)
 *   lowerFreq  = 133.33 Hz
 *   upperFreq  = 6853.8 Hz
 */
class MfccExtractor(
    private val sampleRate: Int = AudioRecorderEngine.SAMPLE_RATE,
    private val frameSize: Int = 512,
    private val hopSize: Int = 256,
    private val nMfcc: Int = 13,
    private val nMelFilters: Int = 40,
    private val lowerFreq: Double = 133.33,
    private val upperFreq: Double = 6853.8
) {
    companion object {
        private const val TAG = "MfccExtractor"
    }

    /** Accumulated MFCC frames */
    private val frames = mutableListOf<FloatArray>()

    /** All PCM samples collected so far */
    private val allSamples = mutableListOf<Float>()

    /**
     * Feed a PCM chunk (ShortArray from AudioRecorderEngine).
     */
    fun processChunk(pcm: ShortArray) {
        for (s in pcm) {
            allSamples.add(s / 32768.0f)
        }
    }

    /**
     * Extract aggregated 13-dim MFCC feature vector (matching mlvanguards pipeline).
     *
     * Steps:
     * 1. Frame the audio
     * 2. Windowing (Hamming)
     * 3. FFT (power spectrum)
     * 4. Mel filter bank
     * 5. Log energy
     * 6. DCT → MFCC coefficients
     * 7. Mean over time + z-score normalization (audio_preprocess.py)
     */
    fun extractFeatures(): FloatArray {
        if (allSamples.size < frameSize) {
            Log.w(TAG, "Not enough samples: ${allSamples.size}")
            return FloatArray(nMfcc)
        }

        val samples = allSamples.toFloatArray()
        frames.clear()

        // Frame + compute MFCC per frame
        var offset = 0
        while (offset + frameSize <= samples.size) {
            val frame = samples.copyOfRange(offset, offset + frameSize)
            applyHammingWindow(frame)
            val powerSpectrum = computePowerSpectrum(frame)
            val melEnergies = applyMelFilterBank(powerSpectrum)
            val mfcc = computeDCT(melEnergies)
            frames.add(mfcc)
            offset += hopSize
        }

        if (frames.isEmpty()) return FloatArray(nMfcc)

        // Aggregate: mean over time (np.mean(mfccs, axis=1))
        val mean = FloatArray(nMfcc)
        for (f in frames) {
            for (i in 0 until nMfcc) {
                mean[i] += f[i]
            }
        }
        for (i in 0 until nMfcc) mean[i] /= frames.size.toFloat()

        // Std for z-score normalization (audio_preprocess.py)
        val std = FloatArray(nMfcc)
        for (f in frames) {
            for (i in 0 until nMfcc) {
                val d = f[i] - mean[i]
                std[i] += d * d
            }
        }
        for (i in 0 until nMfcc) {
            std[i] = sqrt((std[i] / frames.size.toFloat()).toDouble()).toFloat()
            if (std[i] < 1e-6f) std[i] = 1e-6f
        }

        // Z-score normalization
        val normalized = FloatArray(nMfcc)
        val globalMean = mean.average().toFloat()
        for (i in 0 until nMfcc) {
            normalized[i] = (mean[i] - globalMean) / std[i]
        }

        Log.d(TAG, "MFCC from ${frames.size} frames: ${normalized.take(5)}")
        return normalized
    }

    fun reset() {
        frames.clear()
        allSamples.clear()
    }

    // ── Hamming Window ────────────────────────────────────────────────────────

    private fun applyHammingWindow(frame: FloatArray) {
        val n = frame.size
        for (i in 0 until n) {
            frame[i] *= (0.54 - 0.46 * cos(2.0 * PI * i / (n - 1))).toFloat()
        }
    }

    // ── Power Spectrum via FFT (Cooley–Tukey radix-2) ─────────────────────────

    private fun computePowerSpectrum(frame: FloatArray): FloatArray {
        val n = nextPowerOf2(frame.size)
        val real = FloatArray(n)
        val imag = FloatArray(n)
        frame.copyInto(real)

        fft(real, imag)

        val spectrumSize = n / 2 + 1
        val power = FloatArray(spectrumSize)
        for (i in 0 until spectrumSize) {
            power[i] = (real[i] * real[i] + imag[i] * imag[i]) / n
        }
        return power
    }

    private fun fft(real: FloatArray, imag: FloatArray) {
        val n = real.size
        if (n <= 1) return

        // Bit-reversal permutation
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                var tmp = real[i]; real[i] = real[j]; real[j] = tmp
                tmp = imag[i]; imag[i] = imag[j]; imag[j] = tmp
            }
        }

        // Cooley–Tukey butterfly
        var len = 2
        while (len <= n) {
            val angle = -2.0 * PI / len
            val wReal = cos(angle).toFloat()
            val wImag = sin(angle).toFloat()
            var i = 0
            while (i < n) {
                var curReal = 1.0f
                var curImag = 0.0f
                for (k in 0 until len / 2) {
                    val tReal = curReal * real[i + k + len / 2] - curImag * imag[i + k + len / 2]
                    val tImag = curReal * imag[i + k + len / 2] + curImag * real[i + k + len / 2]
                    real[i + k + len / 2] = real[i + k] - tReal
                    imag[i + k + len / 2] = imag[i + k] - tImag
                    real[i + k] += tReal
                    imag[i + k] += tImag
                    val newReal = curReal * wReal - curImag * wImag
                    val newImag = curReal * wImag + curImag * wReal
                    curReal = newReal
                    curImag = newImag
                }
                i += len
            }
            len = len shl 1
        }
    }

    // ── Mel Filter Bank ───────────────────────────────────────────────────────

    private fun applyMelFilterBank(powerSpectrum: FloatArray): FloatArray {
        val nfft = (powerSpectrum.size - 1) * 2
        val melLow = hzToMel(lowerFreq)
        val melHigh = hzToMel(upperFreq)

        // Linearly spaced mel points
        val melPoints = DoubleArray(nMelFilters + 2)
        for (i in melPoints.indices) {
            melPoints[i] = melLow + i * (melHigh - melLow) / (nMelFilters + 1)
        }

        // Convert back to Hz, then to FFT bin indices
        val bins = IntArray(melPoints.size)
        for (i in melPoints.indices) {
            val hz = melToHz(melPoints[i])
            bins[i] = ((hz * (nfft + 1)) / sampleRate).toInt().coerceIn(0, powerSpectrum.size - 1)
        }

        val melEnergies = FloatArray(nMelFilters)
        for (m in 0 until nMelFilters) {
            val start = bins[m]
            val center = bins[m + 1]
            val end = bins[m + 2]

            for (k in start until center) {
                if (center > start) {
                    melEnergies[m] += powerSpectrum[k] * (k - start).toFloat() / (center - start)
                }
            }
            for (k in center until end) {
                if (end > center) {
                    melEnergies[m] += powerSpectrum[k] * (end - k).toFloat() / (end - center)
                }
            }
        }

        // Log compression
        for (i in melEnergies.indices) {
            melEnergies[i] = ln(melEnergies[i].coerceAtLeast(1e-10f).toDouble()).toFloat()
        }
        return melEnergies
    }

    // ── DCT (Type-II) → MFCC ─────────────────────────────────────────────────

    private fun computeDCT(melEnergies: FloatArray): FloatArray {
        val mfcc = FloatArray(nMfcc)
        val nMel = melEnergies.size
        for (k in 0 until nMfcc) {
            var sum = 0.0
            for (n in 0 until nMel) {
                sum += melEnergies[n] * cos(PI * k * (2.0 * n + 1) / (2.0 * nMel))
            }
            mfcc[k] = sum.toFloat()
        }
        return mfcc
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun hzToMel(hz: Double): Double = 2595.0 * log10(1.0 + hz / 700.0)
    private fun melToHz(mel: Double): Double = 700.0 * (10.0.pow(mel / 2595.0) - 1.0)

    private fun nextPowerOf2(n: Int): Int {
        var v = n - 1
        v = v or (v shr 1)
        v = v or (v shr 2)
        v = v or (v shr 4)
        v = v or (v shr 8)
        v = v or (v shr 16)
        return v + 1
    }
}
