package com.karaokebook.csv

/** Minimal RFC 4180 reader: comma separator, double-quote quoting, CRLF or LF line endings. */
internal object CsvReader {

    /** A record and the (1-based) line it starts on. */
    data class Record(val line: Int, val fields: List<String>)

    class MalformedCsvException(val line: Int, message: String) : Exception(message)

    fun read(text: String): List<Record> {
        val records = mutableListOf<Record>()
        val fields = mutableListOf<String>()
        val field = StringBuilder()
        var line = 1
        var recordStartLine = 1
        var inQuotes = false
        var quoteStartLine = 1
        var fieldWasQuoted = false
        var i = 0

        fun endRecord() {
            fields += field.toString()
            field.clear()
            val blank = fields.size == 1 && fields[0].isBlank() && !fieldWasQuoted
            if (!blank) records += Record(recordStartLine, fields.toList())
            fields.clear()
            fieldWasQuoted = false
        }

        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                when {
                    c == '"' && i + 1 < text.length && text[i + 1] == '"' -> { field.append('"'); i++ }
                    c == '"' -> inQuotes = false
                    else -> { if (c == '\n') line++; field.append(c) }
                }
            } else {
                when (c) {
                    '"' -> {
                        if (field.isNotBlank()) {
                            throw MalformedCsvException(line, "unexpected quote inside an unquoted field")
                        }
                        field.clear()
                        inQuotes = true
                        fieldWasQuoted = true
                        quoteStartLine = line
                    }
                    ',' -> { fields += field.toString(); field.clear(); fieldWasQuoted = false }
                    '\r' -> Unit
                    '\n' -> { endRecord(); line++; recordStartLine = line }
                    else -> {
                        if (fieldWasQuoted && !c.isWhitespace()) {
                            throw MalformedCsvException(line, "unexpected text after a closing quote")
                        }
                        field.append(c)
                    }
                }
            }
            i++
        }
        if (inQuotes) throw MalformedCsvException(quoteStartLine, "quote opened here is never closed")
        if (field.isNotEmpty() || fields.isNotEmpty() || fieldWasQuoted) endRecord()
        return records
    }
}
