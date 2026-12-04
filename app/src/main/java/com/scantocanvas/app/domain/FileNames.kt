package com.scantocanvas.app.domain

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object FileNames {
    fun pdfBaseName(raw: String): String {
        val cleaned = raw.trim()
            .replace(Regex("""[\\/:*?"<>|]"""), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .trim()
        return cleaned.ifBlank { "Scan" }.take(80).trim().ifBlank { "Scan" }
    }

    fun pdfFileName(raw: String): String = pdfBaseName(raw) + ".pdf"

    fun defaultScanName(now: LocalDateTime = LocalDateTime.now()): String {
        val stamp = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm"))
        return "Scan-$stamp"
    }
}
