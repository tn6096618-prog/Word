package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.StringReader
import java.util.zip.ZipInputStream

sealed interface ParsedDocument {
    val fileName: String
    val mimeType: String

    data class TextContent(
        override val fileName: String,
        override val mimeType: String,
        val text: String
    ) : ParsedDocument

    data class ImageContent(
        override val fileName: String,
        override val mimeType: String,
        val bitmap: Bitmap
    ) : ParsedDocument

    data class PdfContent(
        override val fileName: String,
        override val mimeType: String,
        val bytes: ByteArray
    ) : ParsedDocument
}

object DocumentParser {
    private const val MAX_TEXT_CHARS = 60_000
    private const val MAX_PDF_BYTES = 10 * 1024 * 1024 // 10 MB inline limit safety

    fun getFileName(context: Context, uri: Uri): String {
        var name = "curriculum_file"
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) name = cursor.getString(idx) ?: name
                }
            }
        } catch (_: Exception) {
        }
        return name.take(180)
    }

    fun parse(context: Context, uri: Uri): Result<ParsedDocument> = runCatching {
        val resolver = context.contentResolver
        val fileName = getFileName(context, uri)
        val mime = resolver.getType(uri) ?: guessMimeFromName(fileName)
        val lowerName = fileName.lowercase()

        when {
            mime.startsWith("image/") || lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") || lowerName.endsWith(".png") -> {
                val bitmap = decodeDownsampledBitmap(context, uri, 1600)
                    ?: throw IllegalStateException("تعذّر قراءة الصورة المختارة.")
                ParsedDocument.ImageContent(fileName, mime, bitmap)
            }

            mime == "application/pdf" || lowerName.endsWith(".pdf") -> {
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("تعذّر فتح ملف PDF.")
                if (bytes.size > MAX_PDF_BYTES) {
                    throw IllegalStateException("حجم ملف PDF كبير جداً (الحد الأقصى 10 ميجابايت).")
                }
                ParsedDocument.PdfContent(fileName, "application/pdf", bytes)
            }

            lowerName.endsWith(".docx") || mime.contains("wordprocessingml") -> {
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("تعذّر قراءة ملف DOCX.")
                val text = extractDocxText(bytes).take(MAX_TEXT_CHARS)
                if (text.isBlank()) throw IllegalStateException("ملف DOCX لا يحتوي على نص قابل للاستخراج.")
                ParsedDocument.TextContent(fileName, mime, text)
            }

            lowerName.endsWith(".xlsx") || mime.contains("spreadsheetml") -> {
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("تعذّر قراءة ملف XLSX.")
                val text = extractXlsxText(bytes).take(MAX_TEXT_CHARS)
                if (text.isBlank()) throw IllegalStateException("ملف XLSX لا يحتوي على بيانات مفردات.")
                ParsedDocument.TextContent(fileName, mime, text)
            }

            else -> {
                val text = resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?.take(MAX_TEXT_CHARS)
                    ?: throw IllegalStateException("تعذّر قراءة الملف النصي.")
                if (text.isBlank()) throw IllegalStateException("الملف المختار فارغ.")
                ParsedDocument.TextContent(fileName, mime, text)
            }
        }
    }

    private fun guessMimeFromName(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "pdf" -> "application/pdf"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "csv" -> "text/csv"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        else -> "text/plain"
    }

    private fun decodeDownsampledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
    }

    private fun extractDocxText(bytes: ByteArray): String {
        var docXml: String? = null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    docXml = zis.bufferedReader(Charsets.UTF_8).readText()
                    break
                }
                entry = zis.nextEntry
            }
        }
        val xml = docXml ?: return ""
        val sb = StringBuilder()
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(xml))
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.TEXT -> {
                    val t = parser.text
                    if (!t.isNullOrEmpty()) sb.append(t)
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "tc" -> sb.append(" | ")
                        "p", "tr" -> sb.append("\n")
                    }
                }
            }
            event = parser.next()
        }
        return sb.toString().lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
    }

    private fun extractXlsxText(bytes: ByteArray): String {
        var sharedStringsXml: String? = null
        var sheetXml: String? = null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when {
                    entry.name == "xl/sharedStrings.xml" -> {
                        sharedStringsXml = zis.bufferedReader(Charsets.UTF_8).readText()
                    }
                    entry.name == "xl/worksheets/sheet1.xml" -> {
                        sheetXml = zis.bufferedReader(Charsets.UTF_8).readText()
                    }
                }
                entry = zis.nextEntry
            }
        }
        val sharedStrings = mutableListOf<String>()
        sharedStringsXml?.let { xml ->
            val parser = XmlPullParserFactory.newInstance().newPullParser()
            parser.setInput(StringReader(xml))
            var current = StringBuilder()
            var inSi = false
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> if (parser.name == "si") {
                        inSi = true
                        current = StringBuilder()
                    }
                    XmlPullParser.TEXT -> if (inSi) current.append(parser.text.orEmpty())
                    XmlPullParser.END_TAG -> if (parser.name == "si") {
                        sharedStrings.add(current.toString().trim())
                        inSi = false
                    }
                }
                event = parser.next()
            }
        }

        val sheet = sheetXml ?: return sharedStrings.joinToString("\n")
        val rows = mutableListOf<String>()
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(sheet))
        var currentRow = mutableListOf<String>()
        var cellType = ""
        var inVal = false
        var cellText = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableListOf()
                    "c" -> cellType = parser.getAttributeValue(null, "t").orEmpty()
                    "v", "t" -> {
                        inVal = true
                        cellText = StringBuilder()
                    }
                }
                XmlPullParser.TEXT -> if (inVal) cellText.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v", "t" -> {
                        inVal = false
                        val raw = cellText.toString().trim()
                        val resolved = if (cellType == "s") {
                            raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: raw
                        } else {
                            raw
                        }
                        if (resolved.isNotEmpty()) currentRow.add(resolved)
                    }
                    "row" -> if (currentRow.isNotEmpty()) rows.add(currentRow.joinToString(" | "))
                }
            }
            event = parser.next()
        }
        return rows.joinToString("\n")
    }
}
