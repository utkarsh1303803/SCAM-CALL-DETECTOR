package com.kuldeep.aicallguardian.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlin.coroutines.coroutineContext

/**
 * AudioRecorderEngine
 *
 * Records call audio using VOICE_COMMUNICATION (falls back to MIC).
 * Emits chunks of raw PCM-16bit samples as Flow<ShortArray>.
 *
 * Config: 16 kHz, MONO, PCM_16BIT — matches mlvanguards MFCC pipeline.
 */
class AudioRecorderEngine {

    companion object {
        private const val TAG = "AudioRecorderEngine"
        const val SAMPLE_RATE = 16000
        const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }

    private var audioRecord: AudioRecord? = null

    /**
     * Returns a Flow that emits ShortArray chunks of PCM audio.
     * Collects on IO dispatcher; call from a coroutine scope.
     */
    fun audioChunks(): Flow<ShortArray> = flow {
        val minBufSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        val bufferSize = minBufSize * 4  // 4x for safety (spec requirement)

        val record = createAudioRecord(bufferSize)
            ?: run {
                Log.e(TAG, "Failed to create AudioRecord")
                return@flow
            }

        audioRecord = record
        record.startRecording()
        Log.i(TAG, "AudioRecord started — source: ${record.audioSource}, bufSize: $bufferSize")

        val buffer = ShortArray(bufferSize / 2)
        try {
            while (coroutineContext.isActive) {
                val read = record.read(buffer, 0, buffer.size)
                if (read > 0) {
                    emit(buffer.copyOf(read))
                }
            }
        } finally {
            record.stop()
            record.release()
            audioRecord = null
            Log.i(TAG, "AudioRecord stopped and released")
        }
    }.flowOn(Dispatchers.IO)

    private fun createAudioRecord(bufferSize: Int): AudioRecord? {
        // Try VOICE_COMMUNICATION first (captures in-call audio)
        val sources = listOf(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC
        )
        for (source in sources) {
            try {
                val record = AudioRecord(source, SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT, bufferSize)
                if (record.state == AudioRecord.STATE_INITIALIZED) {
                    Log.i(TAG, "AudioRecord created with source=$source")
                    return record
                } else {
                    record.release()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Source $source failed: ${e.message}")
            }
        }
        return null
    }

    fun stop() {
        audioRecord?.let {
            if (it.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                it.stop()
            }
            it.release()
            audioRecord = null
        }
    }
}
