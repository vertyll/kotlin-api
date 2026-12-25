package com.vertyll.kotlinapi.translation.dto

/** How many texts of a spreadsheet differed from the catalogue, counted by key, and how many did not. */
data class TranslationImportResponseDto(
    val updated: Int,
    val unchanged: Int,
)
