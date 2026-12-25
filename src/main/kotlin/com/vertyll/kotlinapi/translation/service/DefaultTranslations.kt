package com.vertyll.kotlinapi.translation.service

import com.vertyll.kotlinapi.translation.model.Language
import com.vertyll.kotlinapi.translation.model.LocalizedText
import org.springframework.core.io.ClassPathResource
import tools.jackson.core.type.TypeReference
import tools.jackson.databind.ObjectMapper

/**
 * The catalogue shipped on the classpath (`i18n/{pl,en}.json`), the source of every default.
 * A key may have a message in one language only: the other is empty, and an administrator fills it in.
 */
object DefaultTranslations {
    private val MESSAGES = object : TypeReference<Map<String, String>>() {}

    fun load(objectMapper: ObjectMapper): Map<String, LocalizedText> {
        val byLanguage = Language.entries.associateWith { read(objectMapper, it) }
        val keys = byLanguage.values.flatMapTo(sortedSetOf()) { it.keys }
        return keys.associateWithTo(sortedMapOf()) { key ->
            val text =
                LocalizedText(
                    pl = byLanguage.getValue(Language.PL)[key].orEmpty(),
                    en = byLanguage.getValue(Language.EN)[key].orEmpty(),
                )
            check(Language.entries.any(text::has)) { "No message for $key" }
            Language.entries.forEach { language ->
                val message = text.of(language)
                check(
                    IcuMessages.isValid(message) &&
                        IcuMessages.requiredPluralForms(language = language.code, message = message) == null,
                ) { "Invalid ICU message $key (${language.code})" }
            }
            text
        }
    }

    private fun read(
        objectMapper: ObjectMapper,
        language: Language,
    ): Map<String, String> =
        ClassPathResource("i18n/${language.code}.json").inputStream.use {
            objectMapper.readValue(it, MESSAGES)
        }
}
