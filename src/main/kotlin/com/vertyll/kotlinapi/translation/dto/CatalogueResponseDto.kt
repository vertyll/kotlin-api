package com.vertyll.kotlinapi.translation.dto

/** The messages of one language by their keys, in an object so that a field can be added without breaking a client. */
data class CatalogueResponseDto(
    val language: String,
    val entries: Map<String, String>,
)
