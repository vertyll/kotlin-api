package com.vertyll.kotlinapi.translation.service

import com.vertyll.kotlinapi.translation.model.LocalizedText

/** One row of an imported spreadsheet; a text left out is empty. */
data class TranslationRow(
    val number: Int,
    val key: String,
    val messages: LocalizedText,
)
