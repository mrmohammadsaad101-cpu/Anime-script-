package com.example.data.importdoc

object TextChunker {

    const val DEFAULT_CHUNK_SIZE = 3200
    const val MAX_TOTAL_CHUNKS = 12

    data class ChunkResult(
        val chunks: List<String>,
        val wasTruncated: Boolean,
        val totalEstimatedChunks: Int
    )

    fun estimateChunkCount(text: String, chunkSize: Int = DEFAULT_CHUNK_SIZE): Int {
        val cleaned = normalizeText(text)
        if (cleaned.isEmpty()) return 0
        return splitAll(cleaned, chunkSize).size
    }

    fun chunk(
        text: String,
        chunkSize: Int = DEFAULT_CHUNK_SIZE,
        maxChunks: Int = 6
    ): ChunkResult {
        val cleaned = normalizeText(text)
        if (cleaned.isEmpty()) return ChunkResult(emptyList(), false, 0)
        val all = splitAll(cleaned, chunkSize)
        val limit = maxChunks.coerceIn(1, MAX_TOTAL_CHUNKS)
        return ChunkResult(
            chunks = all.take(limit),
            wasTruncated = all.size > limit,
            totalEstimatedChunks = all.size
        )
    }

    fun normalizeText(raw: String): String {
        return raw
            .replace("\uFEFF", "")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace(Regex("[ \t]+"), " ")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun splitAll(text: String, chunkSize: Int): List<String> {
        if (text.length <= chunkSize) return listOf(text)
        val paragraphs = text.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<String>()
        val current = StringBuilder()

        fun flush() {
            if (current.isNotEmpty()) {
                result.add(current.toString().trim())
                current.clear()
            }
        }

        for (para in paragraphs) {
            if (para.length > chunkSize) {
                flush()
                splitLongParagraph(para, chunkSize).forEach { result.add(it) }
            } else if (current.isEmpty()) {
                current.append(para)
            } else if (current.length + 2 + para.length <= chunkSize) {
                current.append("\n\n").append(para)
            } else {
                flush()
                current.append(para)
            }
        }
        flush()
        return result
    }

    private fun splitLongParagraph(paragraph: String, chunkSize: Int): List<String> {
        val sentences = paragraph.split(Regex("(?<=[.!?。！？])\\s+"))
        val parts = mutableListOf<String>()
        val current = StringBuilder()

        fun flush() {
            if (current.isNotEmpty()) {
                parts.add(current.toString().trim())
                current.clear()
            }
        }

        for (sentence in sentences) {
            if (sentence.length > chunkSize) {
                flush()
                var index = 0
                while (index < sentence.length) {
                    val end = (index + chunkSize).coerceAtMost(sentence.length)
                    val slice = if (end < sentence.length) {
                        val lastSpace = sentence.lastIndexOf(' ', end)
                        if (lastSpace > index + chunkSize / 2) lastSpace else end
                    } else end
                    parts.add(sentence.substring(index, slice).trim())
                    index = if (slice == index) end else slice
                }
            } else if (current.isEmpty()) {
                current.append(sentence)
            } else if (current.length + 1 + sentence.length <= chunkSize) {
                current.append(' ').append(sentence)
            } else {
                flush()
                current.append(sentence)
            }
        }
        flush()
        return parts.filter { it.isNotEmpty() }
    }
}
