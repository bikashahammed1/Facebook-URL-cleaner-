package com.example.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FileExportUtils {

    private const val UTF8_BOM = "\uFEFF"

    /**
     * Generates Excel-compatible UTF-8 BOM CSV with original, clean URL, type, status, reason, and timestamp.
     */
    fun toCsv(items: List<UrlResultItem>, includeFailed: Boolean = true, includeSuccess: Boolean = true): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val filtered = items.filter {
            when (it.status) {
                ConversionStatus.SUCCESS -> includeSuccess
                ConversionStatus.FAILED -> includeFailed
                ConversionStatus.DUPLICATE -> includeSuccess && includeFailed
            }
        }
        val sb = StringBuilder(UTF8_BOM)
        sb.appendLine("Original URL,Clean Facebook URL,Status,Source Type,Details,Timestamp")
        for (item in filtered) {
            sb.append(escapeCsv(item.originalUrl)).append(',')
                .append(escapeCsv(item.cleanUrl)).append(',')
                .append(escapeCsv(item.status.label)).append(',')
                .append(escapeCsv(item.sourceType.label)).append(',')
                .append(escapeCsv(item.reason)).append(',')
                .append(escapeCsv(dateFormat.format(Date(item.timestampMs))))
                .appendLine()
        }
        return sb.toString()
    }

    /**
     * Extracts URLs from imported CSV or TXT file contents safely.
     */
    fun parseImportedText(content: String, isCsv: Boolean): List<String> {
        if (content.isBlank()) return emptyList()
        if (!isCsv) {
            return content.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toList()
        }

        val lines = content.removePrefix(UTF8_BOM).lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (lines.isEmpty()) return emptyList()

        val extracted = mutableListOf<String>()
        val firstCells = parseCsvLine(lines.first())
        val isHeader = firstCells.any {
            val l = it.lowercase(Locale.ROOT)
            l.contains("url") || l.contains("link") || l.contains("original") || l.contains("status")
        }
        val startIdx = if (isHeader) 1 else 0

        for (i in startIdx until lines.size) {
            val cells = parseCsvLine(lines[i])
            if (cells.isEmpty()) continue
            val urlCell = cells.firstOrNull { cell ->
                val l = cell.lowercase(Locale.ROOT)
                l.startsWith("http://") || l.startsWith("https://") ||
                    l.contains("facebook.com") || l.contains("fb.com") || l.contains("fb.me")
            } ?: cells.firstOrNull { it.isNotBlank() }
            if (!urlCell.isNullOrBlank()) {
                extracted.add(urlCell.trim())
            }
        }
        return extracted
    }

    private fun escapeCsv(value: String): String {
        val sanitized = value.replace("\r", " ").replace("\n", " ")
        return if (sanitized.contains(',') || sanitized.contains('"') || sanitized.contains('\n')) {
            "\"" + sanitized.replace("\"", "\"\"") + "\""
        } else {
            sanitized
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.setLength(0)
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString().trim())
        return result
    }

    fun formatCompactCount(count: Int): String = when {
        count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
        count >= 10_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
        count >= 1_000 -> String.format(Locale.US, "%,d", count)
        else -> count.toString()
    }
}
