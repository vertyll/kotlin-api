package com.vertyll.kotlinapi.translation.dto

import com.vertyll.kotlinapi.translation.model.Language
import com.vertyll.kotlinapi.translation.model.LocalizedText
import com.vertyll.kotlinapi.translation.model.Translation
import java.time.Instant

data class TranslationResponseDto(
    val key: String,
    val messages: LocalizedText,
    val defaults: LocalizedText,
    /** The languages an administrator has worded differently from the default. */
    val customized: List<String>,
    /** Those of them whose default has changed since, each with the default it was written against. */
    val outdated: Map<String, String>,
    val updatedAt: Instant,
) {
    companion object {
        fun of(translation: Translation) =
            TranslationResponseDto(
                key = translation.key,
                messages = translation.messages(),
                defaults = translation.defaults(),
                customized = Language.entries.filter { translation.text(it).isCustomized() }.map { it.code },
                outdated =
                    Language.entries
                        .filter { translation.text(it).isOutdated() }
                        .associate { it.code to translation.text(it).overriddenDefault.orEmpty() },
                updatedAt = translation.updatedAt,
            )
    }
}
