package com.vertyll.kotlinapi.translation.dto

/** What is wrong with a row of a spreadsheet; without a language, it concerns the whole row. */
data class RejectedTranslationDto(
    val row: Int,
    val key: String,
    val language: String?,
    val code: String,
    val args: Map<String, Any>,
)
