package com.vertyll.kotlinapi.translation.dto

import com.vertyll.kotlinapi.translation.model.Language
import com.vertyll.kotlinapi.translation.model.Translation
import java.time.Instant

data class TranslationResponseDto(
    val key: String,
    val translations: List<KeyTranslationDto>,
    val updatedAt: Instant,
) {
    companion object {
        fun of(translation: Translation) =
            TranslationResponseDto(
                key = translation.key,
                translations = Language.entries.map { KeyTranslationDto.of(translation, it) },
                updatedAt = translation.updatedAt,
            )
    }
}
