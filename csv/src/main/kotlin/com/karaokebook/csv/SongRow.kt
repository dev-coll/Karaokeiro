package com.karaokebook.csv

/** One song as read from the catalog CSV. */
data class SongRow(
    val number: Int,
    val name: String,
    /** Empty when the CSV leaves it blank. */
    val author: String,
    /** Empty when the CSV leaves it blank. */
    val beginning: String,
)
