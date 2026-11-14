package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PickedMediaPayload(
    val uriString: String,
    val mimeType: String,
    val base64Data: String,
    val displayLabel: String
)

class MediaAudioHelper(private val context: Context) {

    private var recordingJob: Job? = null
    private var pcmOutputStream: ByteArrayOutputStream? = null
    private var isCurrentlyRecording = false
    private var fallbackTts: TextToSpeech? = null
    private var ttsInitialized = false

    init {
        try {
            fallbackTts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    fallbackTts?.language = Locale.forLanguageTag("es-ES")
                    ttsInitialized = true
                }
            }
        } catch (_: Exception) {
            // Safe ignore on environments without system TTS engine
        }
    }

    @SuppressLint("MissingPermission")
    fun startRecordingWav(scope: CoroutineScope): Boolean {
        if (isCurrentlyRecording) return true
        val sampleRate = 16000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT
        val minBufSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        if (minBufSize <= 0) return false

        return try {
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                minBufSize * 2
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                return false
            }
            val output = ByteArrayOutputStream()
            pcmOutputStream = output
            isCurrentlyRecording = true
            recorder.startRecording()

            recordingJob = scope.launch(Dispatchers.IO) {
                val buffer = ByteArray(minBufSize)
                try {
                    while (isActive && isCurrentlyRecording) {
                        val read = recorder.read(buffer, 0, buffer.size)
                        if (read > 0) {
                            output.write(buffer, 0, read)
                        }
                    }
                } finally {
                    try {
                        recorder.stop()
                    } catch (_: Exception) {}
                    recorder.release()
                }
            }
            true
        } catch (_: Exception) {
            isCurrentlyRecording = false
            false
        }
    }

    suspend fun stopRecordingAndGetWavBase64(): String? = withContext(Dispatchers.IO) {
        if (!isCurrentlyRecording) return@withContext null
        isCurrentlyRecording = false
        recordingJob?.join()
        recordingJob = null

        val rawPcm = pcmOutputStream?.toByteArray() ?: return@withContext null
        if (rawPcm.isEmpty()) return@withContext null
        val wavBytes = wrapPcmInWavHeader(rawPcm, sampleRate = 16000, channels = 1, bitsPerSample = 16)
        Base64.encodeToString(wavBytes, Base64.NO_WRAP)
    }

    private fun wrapPcmInWavHeader(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val totalDataLen = pcmData.size + 36
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)

        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(totalDataLen)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16) // Subchunk1Size for PCM
        header.putShort(1) // AudioFormat 1 = PCM
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort(blockAlign)
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(pcmData.size)

        val output = ByteArray(44 + pcmData.size)
        System.arraycopy(header.array(), 0, output, 0, 44)
        System.arraycopy(pcmData, 0, output, 44, pcmData.size)
        return output
    }

    suspend fun playGeminiAudioOrFallback(audioBase64: String?, fallbackText: String) {
        if (!audioBase64.isNullOrBlank()) {
            val played = withContext(Dispatchers.IO) {
                try {
                    val bytes = Base64.decode(audioBase64, Base64.DEFAULT)
                    val pcmOffset = if (bytes.size > 44 &&
                        bytes[0] == 'R'.code.toByte() &&
                        bytes[1] == 'I'.code.toByte()
                    ) 44 else 0
                    val sampleRate = 24000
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

                    track.play()
                    track.write(bytes, pcmOffset, bytes.size - pcmOffset)
                    track.stop()
                    track.release()
                    true
                } catch (_: Exception) {
                    false
                }
            }
            if (played) return
        }

        if (ttsInitialized) {
            fallbackTts?.speak(
                fallbackText.take(350),
                TextToSpeech.QUEUE_FLUSH,
                null,
                "aegis_tts_${System.currentTimeMillis()}"
            )
        }
    }

    suspend fun readMediaUriAsBase64(uri: Uri): PickedMediaPayload? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val rawMime = resolver.getType(uri) ?: "image/jpeg"

        try {
            if (rawMime.startsWith("video")) {
                // Read raw video bytes if <= 8MB; otherwise extract representative keyframe
                val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                if (rawBytes != null && rawBytes.size <= 8 * 1024 * 1024) {
                    return@withContext PickedMediaPayload(
                        uriString = uri.toString(),
                        mimeType = rawMime,
                        base64Data = Base64.encodeToString(rawBytes, Base64.NO_WRAP),
                        displayLabel = "Video (${rawBytes.size / 1024} KB)"
                    )
                }
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, uri)
                val frameBitmap = retriever.getFrameAtTime(0)
                retriever.release()
                if (frameBitmap != null) {
                    return@withContext PickedMediaPayload(
                        uriString = uri.toString(),
                        mimeType = "image/jpeg",
                        base64Data = bitmapToBase64(frameBitmap),
                        displayLabel = "Video Frame HD (Keyframe extraído)"
                    )
                }
            }

            val inputStream = resolver.openInputStream(uri) ?: return@withContext null
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            if (originalBitmap != null) {
                val scaled = scaleBitmapDown(originalBitmap, maxDimension = 1280)
                PickedMediaPayload(
                    uriString = uri.toString(),
                    mimeType = "image/jpeg",
                    base64Data = bitmapToBase64(scaled),
                    displayLabel = "Imagen (${scaled.width}x${scaled.height})"
                )
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun bitmapToBase64(bitmap: Bitmap, quality: Int = 82): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun scaleBitmapDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap
        val ratio = width.toFloat() / height.toFloat()
        val (newW, newH) = if (ratio > 1f) {
            maxDimension to (maxDimension / ratio).toInt().coerceAtLeast(1)
        } else {
            (maxDimension * ratio).toInt().coerceAtLeast(1) to maxDimension
        }
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    fun release() {
        try {
            fallbackTts?.stop()
            fallbackTts?.shutdown()
        } catch (_: Exception) {}
    }
}
