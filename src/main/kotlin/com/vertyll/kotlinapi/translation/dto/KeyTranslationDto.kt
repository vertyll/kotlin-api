package com.vertyll.kotlinapi.translation.dto

import com.vertyll.kotlinapi.translation.model.Language
import com.vertyll.kotlinapi.translation.model.Translation

/** What a key says in one language. */
data class KeyTranslationDto(
    val language: String,
    val text: String,
    val defaultText: String,
    /** Whether an administrator has worded it differently from the default. */
    val customized: Boolean,
    /** The default it was written against, once there is another; it may have been empty. */
    val overriddenDefault: String?,
) {
    companion object {
        fun of(
            translation: Translation,
            language: Language,
        ): KeyTranslationDto {
            val own = translation.text(language)
            return KeyTranslationDto(
                language = language.code,
                text = translation.messages().of(language),
                defaultText = translation.defaults().of(language),
                customized = own.isCustomized(),
                overriddenDefault = if (own.isOutdated()) own.overriddenDefault.orEmpty() else null,
            )
        }
    }
}
