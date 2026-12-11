package com.example.audio

object TextChunker {
    const val MAX_INPUT_CHARACTERS = 25_000
    const val DEFAULT_CHUNK_LIMIT = 1_200

    fun chunk(text: String, maxChunkChars: Int = DEFAULT_CHUNK_LIMIT): List<String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.length <= maxChunkChars) return listOf(trimmed)

        val chunks = mutableListOf<String>()
        val paragraphs = trimmed.split(Regex("\\n+")).map { it.trim() }.filter { it.isNotEmpty() }
        val current = StringBuilder()

        fun flushCurrent() {
            val value = current.toString().trim()
            if (value.isNotEmpty()) {
                chunks.add(value)
            }
            current.setLength(0)
        }

        for (paragraph in paragraphs) {
            if (paragraph.length <= maxChunkChars) {
                if (current.isEmpty()) {
                    current.append(paragraph)
                } else if (current.length + 2 + paragraph.length <= maxChunkChars) {
                    current.append("\n\n").append(paragraph)
                } else {
                    flushCurrent()
                    current.append(paragraph)
                }
            } else {
                flushCurrent()
                val sentences = splitIntoSentences(paragraph)
                for (sentence in sentences) {
                    if (sentence.length <= maxChunkChars) {
                        if (current.isEmpty()) {
                            current.append(sentence)
                        } else if (current.length + 1 + sentence.length <= maxChunkChars) {
                            current.append(' ').append(sentence)
                        } else {
                            flushCurrent()
                            current.append(sentence)
                        }
                    } else {
                        flushCurrent()
                        splitLongSegment(sentence, maxChunkChars, chunks)
                    }
                }
                flushCurrent()
            }
        }
        flushCurrent()

        return chunks
    }

    private fun splitIntoSentences(text: String): List<String> {
        val result = mutableListOf<String>()
        val sentenceRegex = Regex("(?<=[.!?।॥])\\s+")
        val parts = text.split(sentenceRegex).map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) {
            result.add(text)
        } else {
            result.addAll(parts)
        }
        return result
    }

    private fun splitLongSegment(segment: String, maxChars: Int, out: MutableList<String>) {
        var start = 0
        while (start < segment.length) {
            val end = minOf(start + maxChars, segment.length)
            if (end == segment.length) {
                out.add(segment.substring(start, end).trim())
                break
            }

            // Try to break on punctuation or whitespace near the boundary
            val slice = segment.substring(start, end)
            val breakAt = maxOf(
                slice.lastIndexOf(", "),
                slice.lastIndexOf("; "),
                slice.lastIndexOf(": "),
                slice.lastIndexOf(' ')
            )
            val splitPoint = if (breakAt > maxChars / 3) start + breakAt + 1 else end
            val piece = segment.substring(start, splitPoint).trim()
            if (piece.isNotEmpty()) {
                out.add(piece)
            }
            start = splitPoint
            while (start < segment.length && segment[start].isWhitespace()) {
                start++
            }
        }
    }
}
