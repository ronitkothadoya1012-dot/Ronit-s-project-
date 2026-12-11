package com.example.audio

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class AudioPayload(
    val pcmBytes: ByteArray,
    val sampleRate: Int,
    val channels: Int,
    val bitsPerSample: Int
)

object WavCodec {
    private const val DEFAULT_SAMPLE_RATE = 24_000
    private const val DEFAULT_CHANNELS = 1
    private const val DEFAULT_BITS_PER_SAMPLE = 16

    fun parseModelAudio(bytes: ByteArray, mimeType: String): AudioPayload {
        if (bytes.isEmpty()) {
            throw IllegalArgumentException("Audio response is empty.")
        }

        val normalizedMime = mimeType.lowercase()
        if (isRiffWave(bytes) || normalizedMime.contains("wav")) {
            if (isRiffWave(bytes)) {
                return extractPcmFromWav(bytes)
            }
        }

        val sampleRate = parseSampleRateFromMime(normalizedMime) ?: DEFAULT_SAMPLE_RATE
        val channels = parseChannelsFromMime(normalizedMime) ?: DEFAULT_CHANNELS
        val bits = parseBitsFromMime(normalizedMime) ?: DEFAULT_BITS_PER_SAMPLE

        return AudioPayload(
            pcmBytes = bytes,
            sampleRate = sampleRate,
            channels = channels,
            bitsPerSample = bits
        )
    }

    fun combineToWavBytes(parts: List<AudioPayload>): ByteArray {
        require(parts.isNotEmpty()) { "Cannot build WAV from empty audio list." }

        val first = parts.first()
        val totalPcmSize = parts.sumOf { it.pcmBytes.size }
        val output = ByteArrayOutputStream(44 + totalPcmSize)
        output.write(
            buildWavHeader(
                pcmDataSize = totalPcmSize,
                sampleRate = first.sampleRate,
                channels = first.channels,
                bitsPerSample = first.bitsPerSample
            )
        )
        for (part in parts) {
            output.write(part.pcmBytes)
        }
        return output.toByteArray()
    }

    fun estimateDurationMs(payload: AudioPayload): Long {
        val bytesPerSecond = payload.sampleRate.toLong() * payload.channels * (payload.bitsPerSample / 8)
        if (bytesPerSecond <= 0L) return 0L
        return (payload.pcmBytes.size.toLong() * 1000L) / bytesPerSecond
    }

    fun buildWavHeader(
        pcmDataSize: Int,
        sampleRate: Int = DEFAULT_SAMPLE_RATE,
        channels: Int = DEFAULT_CHANNELS,
        bitsPerSample: Int = DEFAULT_BITS_PER_SAMPLE
    ): ByteArray {
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = channels * (bitsPerSample / 8)
        val chunkSize = 36 + pcmDataSize

        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put('R'.code.toByte())
            put('I'.code.toByte())
            put('F'.code.toByte())
            put('F'.code.toByte())
            putInt(chunkSize)
            put('W'.code.toByte())
            put('A'.code.toByte())
            put('V'.code.toByte())
            put('E'.code.toByte())
            put('f'.code.toByte())
            put('m'.code.toByte())
            put('t'.code.toByte())
            put(' '.code.toByte())
            putInt(16) // PCM fmt subchunk size
            putShort(1.toShort()) // AudioFormat = 1 (PCM)
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put('d'.code.toByte())
            put('a'.code.toByte())
            put('t'.code.toByte())
            put('a'.code.toByte())
            putInt(pcmDataSize)
        }.array()
    }

    private fun isRiffWave(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        return bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'A'.code.toByte() &&
            bytes[10] == 'V'.code.toByte() &&
            bytes[11] == 'E'.code.toByte()
    }

    private fun extractPcmFromWav(wavBytes: ByteArray): AudioPayload {
        val buffer = ByteBuffer.wrap(wavBytes).order(ByteOrder.LITTLE_ENDIAN)
        var sampleRate = DEFAULT_SAMPLE_RATE
        var channels = DEFAULT_CHANNELS
        var bitsPerSample = DEFAULT_BITS_PER_SAMPLE
        var dataOffset = -1
        var dataSize = 0

        var offset = 12
        while (offset + 8 <= wavBytes.size) {
            val chunkId = String(wavBytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = buffer.getInt(offset + 4)
            val chunkDataStart = offset + 8
            if (chunkDataStart > wavBytes.size) break

            when (chunkId) {
                "fmt " -> {
                    if (chunkSize < 0) break
                    if (chunkDataStart + 16 <= wavBytes.size) {
                        channels = buffer.getShort(chunkDataStart + 2).toInt() and 0xFFFF
                        sampleRate = buffer.getInt(chunkDataStart + 4)
                        bitsPerSample = buffer.getShort(chunkDataStart + 14).toInt() and 0xFFFF
                    }
                }
                "data" -> {
                    dataOffset = chunkDataStart
                    val remaining = wavBytes.size - chunkDataStart
                    dataSize = if (chunkSize <= 0) remaining else minOf(chunkSize, remaining)
                    break
                }
                else -> {
                    if (chunkSize < 0) break
                }
            }
            val paddedSize = chunkSize + (chunkSize and 1)
            offset = chunkDataStart + paddedSize
        }

        if (dataOffset < 0 || dataSize <= 0) {
            throw IllegalArgumentException("WAV response did not contain a valid audio data chunk.")
        }

        val pcm = wavBytes.copyOfRange(dataOffset, dataOffset + dataSize)
        return AudioPayload(
            pcmBytes = pcm,
            sampleRate = sampleRate.coerceAtLeast(8000),
            channels = channels.coerceIn(1, 2),
            bitsPerSample = if (bitsPerSample == 8 || bitsPerSample == 16 || bitsPerSample == 24) {
                bitsPerSample
            } else {
                DEFAULT_BITS_PER_SAMPLE
            }
        )
    }

    private fun parseSampleRateFromMime(mime: String): Int? {
        val match = Regex("rate=(\\d+)").find(mime) ?: return null
        return match.groupValues[1].toIntOrNull()
    }

    private fun parseChannelsFromMime(mime: String): Int? {
        val match = Regex("channels=(\\d+)").find(mime) ?: return null
        return match.groupValues[1].toIntOrNull()
    }

    private fun parseBitsFromMime(mime: String): Int? {
        return when {
            mime.contains("l16") || mime.contains("pcm_16") -> 16
            mime.contains("l24") -> 24
            mime.contains("l8") -> 8
            else -> null
        }
    }
}
