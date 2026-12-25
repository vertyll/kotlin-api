package com.vertyll.kotlinapi.translation.dto

import com.vertyll.kotlinapi.translation.model.LocalizedText
import jakarta.validation.constraints.Size

data class TranslationRequestDto(
    @field:Size(max = LocalizedText.MAX_LENGTH, message = "validation.translation.tooLong")
    val pl: String,
    @field:Size(max = LocalizedText.MAX_LENGTH, message = "validation.translation.tooLong")
    val en: String,
) {
    fun toLocalizedText() = LocalizedText(pl, en)
}
