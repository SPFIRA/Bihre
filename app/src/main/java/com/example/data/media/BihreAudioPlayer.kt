package com.example.data.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.remote.GeminiRestService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private const val TAG = "BihreAudioPlayer"

/**
 * Plays study notes via Gemini TTS (gemini-3.8-flash-tts) with seamless offline
 * fallback to Android's on-device TextToSpeech engine.
 */
class BihreAudioPlayer(
    context: Context,
    private val gemini: GeminiRestService
) {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var activeTrack: AudioTrack? = null
    private var playbackJob: Job? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                tts?.language = Locale.US
            }
        }
    }

    fun speak(
        scope: CoroutineScope,
        text: String,
        onComplete: () -> Unit,
        onStatus: (String) -> Unit
    ) {
        stop()
        playbackJob = scope.launch {
            if (gemini.isConfigured()) {
                onStatus("Synthesizing with Gemini TTS...")
                val pcmRes = gemini.synthesizeSpeechPcm(text)
                if (pcmRes.isSuccess) {
                    val bytes = pcmRes.getOrThrow()
                    playPcm24k(bytes)
                    onComplete()
                    return@launch
                }
            }
            // Offline / key-unconfigured fallback to Android TextToSpeech
            withContext(Dispatchers.Main) {
                if (ttsReady && tts != null) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) { onComplete() }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) { onComplete() }
                    })
                    tts?.speak(text.take(1200), TextToSpeech.QUEUE_FLUSH, null, "bihre_note")
                } else {
                    onComplete()
                }
            }
        }
    }

    private suspend fun playPcm24k(pcmBytes: ByteArray) = withContext(Dispatchers.IO) {
        try {
            val sampleRate = 24_000
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            activeTrack = track
            track.play()
            track.write(pcmBytes, 0, pcmBytes.size)
            track.stop()
            track.release()
            activeTrack = null
        } catch (e: Exception) {
            Log.e(TAG, "AudioTrack PCM playback error", e)
        }
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        runCatching {
            activeTrack?.stop()
            activeTrack?.release()
        }
        activeTrack = null
        runCatching { tts?.stop() }
    }

    fun release() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
    }
}
