package com.karaokebook.csv

import com.karaokebook.csv.SongCsvParser.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SongCsvParserTest {

    private val header = "number,name,author,beginning"

    private fun valid(text: String) = assertIs<Result.Valid>(SongCsvParser.parse(text)).songs
    private fun errors(text: String) = assertIs<Result.Invalid>(SongCsvParser.parse(text)).errors

    @Test fun `parses a simple file`() {
        val songs = valid("$header\n1234,Evidências,Chitãozinho & Xororó,Quando eu digo que deixei de te amar\n")
        assertEquals(listOf(SongRow(1234, "Evidências", "Chitãozinho & Xororó", "Quando eu digo que deixei de te amar")), songs)
    }

    @Test fun `accepts BOM, CRLF and no trailing newline`() {
        val songs = valid("\uFEFF$header\r\n1,A,B,C\r\n2,D,E,F")
        assertEquals(listOf(1, 2), songs.map { it.number })
    }

    @Test fun `handles quoted commas, escaped quotes and newlines`() {
        val songs = valid("$header\n7,\"Hello, Goodbye\",\"The \"\"Fab\"\" Four\",\"line one\nline two\"\n")
        assertEquals(SongRow(7, "Hello, Goodbye", "The \"Fab\" Four", "line one\nline two"), songs.single())
    }

    @Test fun `author and beginning may be empty, fields are trimmed`() {
        val song = valid("$header\n 5 , Name ,,\n").single()
        assertEquals(SongRow(5, "Name", "", ""), song)
    }

    @Test fun `ignores blank lines`() {
        assertEquals(2, valid("$header\n\n1,A,,\n\n2,B,,\n\n").size)
    }

    @Test fun `rejects wrong header`() {
        val e = errors("num,title,start\n1,A,B\n").single()
        assertEquals(1, e.line)
        assertTrue("number,name,author,beginning" in e.message)
    }

    @Test fun `rejects header without author column`() {
        assertEquals(1, errors("number,name,beginning\n1,A,B\n").single().line)
    }

    @Test fun `rejects empty file and header-only file`() {
        errors("")
        errors("$header\n")
    }

    @Test fun `rejects non-numeric, empty and overflowing numbers`() {
        val e = errors("$header\n12A,A,,\n,B,,\n-3,C,,\n99999999999,D,,\n")
        assertEquals(listOf(2, 3, 4, 5), e.map { it.line })
    }

    @Test fun `rejects duplicated numbers and points to first occurrence`() {
        val e = errors("$header\n10,A,,\n11,B,,\n10,C,,\n").single()
        assertEquals(4, e.line)
        assertTrue("first seen on line 2" in e.message)
    }

    @Test fun `rejects empty name`() {
        assertEquals(2, errors("$header\n1,  ,X,Y\n").single().line)
    }

    @Test fun `rejects wrong column count`() {
        assertEquals(2, errors("$header\n1,A,B\n").single().line)
    }

    @Test fun `reports correct line after a multi-line quoted field`() {
        val e = errors("$header\n1,A,,\"multi\nline\"\nX,B,,\n").single()
        assertEquals(4, e.line)
    }

    @Test fun `rejects unclosed quote`() {
        assertEquals(2, errors("$header\n1,\"A,,\n").single().line)
    }

    @Test fun `collects all errors`() {
        assertEquals(3, errors("$header\nX,A,,\n2,,,\n3,C\n").size)
    }
}
