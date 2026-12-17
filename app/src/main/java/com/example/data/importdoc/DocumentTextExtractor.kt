package com.example.data.importdoc

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

sealed interface ExtractionResult {
    data class Success(
        val fileName: String,
        val text: String,
        val charCount: Int
    ) : ExtractionResult

    data class Error(val message: String) : ExtractionResult
}

class DocumentTextExtractor(private val context: Context) {

    @Volatile
    private var pdfBoxInitialized = false

    suspend fun extract(uri: Uri): ExtractionResult = withContext(Dispatchers.IO) {
        val fileName = resolveFileName(uri) ?: "imported_document"
        val mimeType = context.contentResolver.getType(uri)?.lowercase().orEmpty()
        val ext = fileName.substringAfterLast('.', "").lowercase()

        runCatching {
            val rawText = when {
                ext == "txt" || mimeType.startsWith("text/") -> extractTxt(uri)
                ext == "pdf" || mimeType == "application/pdf" -> extractPdf(uri)
                ext == "docx" || mimeType.contains("wordprocessingml") -> extractDocx(uri)
                else -> return@withContext ExtractionResult.Error(
                    "Unsupported file format ($fileName). Please choose a .txt, .pdf, or .docx document."
                )
            }
            val cleaned = TextChunker.normalizeText(rawText)
            if (cleaned.isEmpty()) {
                val hint = if (ext == "pdf" || mimeType == "application/pdf") {
                    "No selectable text was found in \"$fileName\". It may be a scanned image-only PDF—try pasting the text directly."
                } else {
                    "\"$fileName\" appears to be empty."
                }
                ExtractionResult.Error(hint)
            } else {
                val capped = if (cleaned.length > MAX_EXTRACTED_CHARS) {
                    cleaned.take(MAX_EXTRACTED_CHARS)
                } else cleaned
                ExtractionResult.Success(
                    fileName = fileName,
                    text = capped,
                    charCount = capped.length
                )
            }
        }.getOrElse { error ->
            when (error) {
                is InvalidPasswordException -> ExtractionResult.Error(
                    "\"$fileName\" is password-protected. Please remove the password or paste its text."
                )
                is SecurityException -> ExtractionResult.Error(
                    "Permission denied while reading \"$fileName\". Try picking the file again."
                )
                is OutOfMemoryError -> ExtractionResult.Error(
                    "\"$fileName\" is too large to extract on-device. Try a smaller file or paste a chapter."
                )
                else -> ExtractionResult.Error(
                    "Could not read \"$fileName\": ${error.localizedMessage ?: "unreadable file"}."
                )
            }
        }
    }

    private fun extractTxt(uri: Uri): String {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to open file stream")
        stream.use { input ->
            val bytes = readBounded(input, MAX_RAW_FILE_BYTES)
            return String(bytes, Charsets.UTF_8)
        }
    }

    private fun extractPdf(uri: Uri): String {
        if (!pdfBoxInitialized) {
            synchronized(this) {
                if (!pdfBoxInitialized) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    pdfBoxInitialized = true
                }
            }
        }
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to open PDF stream")
        return stream.use { input ->
            PDDocument.load(input).use { doc ->
                val stripper = PDFTextStripper().apply {
                    sortByPosition = true
                }
                stripper.getText(doc)
            }
        }
    }

    private fun extractDocx(uri: Uri): String {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to open DOCX stream")
        val xmlEntries = linkedMapOf<String, ByteArray>()
        var totalUncompressed = 0L

        ZipInputStream(stream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                if (!entry.isDirectory && (name == "word/document.xml" || name.matches(Regex("word/footnotes\\.xml")))) {
                    val remaining = (MAX_UNCOMPRESSED_DOCX_BYTES - totalUncompressed).coerceAtLeast(0L)
                    if (remaining == 0L) break
                    val data = readBounded(zip, remaining.toInt())
                    totalUncompressed += data.size
                    xmlEntries[name] = data
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val documentBytes = xmlEntries["word/document.xml"]
            ?: throw IllegalArgumentException("Missing word/document.xml in DOCX archive")
        val sb = StringBuilder()
        parseWordXml(documentBytes, sb)
        xmlEntries["word/footnotes.xml"]?.let { notes ->
            sb.append("\n\n")
            parseWordXml(notes, sb)
        }
        return sb.toString()
    }

    private fun parseWordXml(xmlBytes: ByteArray, out: StringBuilder) {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(xmlBytes.inputStream(), "UTF-8")
        var inTextNode = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val local = parser.name.substringAfter(':')
                    when (local) {
                        "t" -> inTextNode = true
                        "tab" -> out.append(' ')
                        "br", "cr" -> out.append('\n')
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inTextNode) out.append(parser.text)
                }
                XmlPullParser.END_TAG -> {
                    val local = parser.name.substringAfter(':')
                    when (local) {
                        "t" -> inTextNode = false
                        "p" -> out.append("\n\n")
                        "tc" -> out.append(' ')
                        "tr" -> out.append('\n')
                    }
                }
            }
            event = parser.next()
        }
    }

    private fun readBounded(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            val allowed = (maxBytes - total).coerceAtMost(read)
            if (allowed > 0) {
                out.write(buffer, 0, allowed)
                total += allowed
            }
            if (total >= maxBytes) break
        }
        return out.toByteArray()
    }

    private fun resolveFileName(uri: Uri): String? {
        if (uri.scheme == "file") return uri.lastPathSegment
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    companion object {
        private const val MAX_RAW_FILE_BYTES = 5 * 1024 * 1024
        private const val MAX_UNCOMPRESSED_DOCX_BYTES = 10L * 1024L * 1024L
        private const val MAX_EXTRACTED_CHARS = 120_000
    }
}
