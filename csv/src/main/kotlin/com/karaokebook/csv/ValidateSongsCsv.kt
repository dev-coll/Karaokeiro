package com.karaokebook.csv

import java.io.File
import kotlin.system.exitProcess

/** Entry point used by the `validateSongsCsv` Gradle task. Usage: ValidateSongsCsv <path-to-csv> */
fun main(args: Array<String>) {
    val file = File(args.singleOrNull() ?: error("Usage: ValidateSongsCsv <path-to-csv>"))
    if (!file.isFile) {
        System.err.println("Song catalog not found at ${file.path}")
        exitProcess(1)
    }
    when (val result = SongCsvParser.parse(file.readText(Charsets.UTF_8))) {
        is SongCsvParser.Result.Valid -> println("${file.name}: ${result.songs.size} songs OK")
        is SongCsvParser.Result.Invalid -> {
            System.err.println(SongCsvParser.formatErrors(file.name, result.errors))
            exitProcess(1)
        }
    }
}
