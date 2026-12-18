package com.karaokebook.csv

/**
 * Parses and validates the song catalog CSV.
 *
 * Contract:
 * - UTF-8, optional BOM, `,` separator, RFC 4180 quoting (`"a, b"`, `""` for a quote).
 * - First line must be exactly [EXPECTED_HEADER] (surrounding spaces ignored).
 * - `number`: required, whole number, unique.
 * - `name`: required.
 * - `author`, `beginning`: optional.
 * - Blank lines are ignored.
 *
 * Validation is all-or-nothing: any error makes the whole file invalid.
 */
object SongCsvParser {

    val EXPECTED_COLUMNS = listOf("number", "name", "author", "beginning")
    val EXPECTED_HEADER = EXPECTED_COLUMNS.joinToString(",")

    sealed interface Result {
        data class Valid(val songs: List<SongRow>) : Result
        data class Invalid(val errors: List<CsvError>) : Result
    }

    data class CsvError(val line: Int, val message: String) {
        override fun toString() = "Line $line: $message"
    }

    fun parse(text: String): Result {
        val records = try {
            CsvReader.read(text.removePrefix("\uFEFF"))
        } catch (e: CsvReader.MalformedCsvException) {
            return Result.Invalid(listOf(CsvError(e.line, e.message ?: "malformed CSV")))
        }

        if (records.isEmpty()) {
            return Result.Invalid(listOf(CsvError(1, "file is empty; the first line must be \"$EXPECTED_HEADER\"")))
        }

        val header = records.first()
        val headerColumns = header.fields.map { it.trim() }
        if (headerColumns != EXPECTED_COLUMNS) {
            return Result.Invalid(
                listOf(
                    CsvError(
                        header.line,
                        "header must be exactly \"$EXPECTED_HEADER\" (found \"${header.fields.joinToString(",")}\")",
                    ),
                ),
            )
        }

        val errors = mutableListOf<CsvError>()
        val songs = mutableListOf<SongRow>()
        val firstLineByNumber = HashMap<Int, Int>()

        for (record in records.drop(1)) {
            if (record.fields.size != EXPECTED_COLUMNS.size) {
                errors += CsvError(
                    record.line,
                    "expected ${EXPECTED_COLUMNS.size} columns but found ${record.fields.size}",
                )
                continue
            }
            val (rawNumber, rawName, rawAuthor, rawBeginning) = record.fields.map { it.trim() }

            val number = rawNumber.takeIf { it.isNotEmpty() && it.all(Char::isDigit) }?.toIntOrNull()
            if (number == null) {
                errors += CsvError(
                    record.line,
                    if (rawNumber.isEmpty()) "'number' is empty" else "'number' must be a whole number (found \"$rawNumber\")",
                )
            } else {
                val firstLine = firstLineByNumber.putIfAbsent(number, record.line)
                if (firstLine != null) {
                    errors += CsvError(record.line, "number $number is duplicated (first seen on line $firstLine)")
                }
            }
            if (rawName.isEmpty()) {
                errors += CsvError(record.line, "'name' cannot be empty")
            }

            if (number != null && rawName.isNotEmpty()) {
                songs += SongRow(number, rawName, rawAuthor, rawBeginning)
            }
        }

        if (errors.isEmpty() && songs.isEmpty()) {
            errors += CsvError(header.line, "file has a header but no songs")
        }

        return if (errors.isEmpty()) Result.Valid(songs) else Result.Invalid(errors)
    }

    /** Human-readable report for build output or logs. */
    fun formatErrors(fileName: String, errors: List<CsvError>, maxShown: Int = 20): String = buildString {
        appendLine("$fileName is invalid:")
        errors.take(maxShown).forEach { appendLine("  $it") }
        if (errors.size > maxShown) appendLine("  ...and ${errors.size - maxShown} more errors")
        appendLine("The first line must be exactly: $EXPECTED_HEADER")
        append("Fix the file and build again.")
    }
}
