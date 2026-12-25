package com.vertyll.kotlinapi.translation.service

import com.vertyll.kotlinapi.translation.dto.RejectedTranslationDto
import com.vertyll.kotlinapi.translation.model.Language
import com.vertyll.kotlinapi.translation.model.LocalizedText
import com.vertyll.kotlinapi.translation.model.Translation

/** Finds everything that is wrong with the rows of a spreadsheet, so that the file is corrected once, not row by row. */
class TranslationImportCheck(
    private val current: Map<String, Translation>,
) {
    fun rejectionsOf(rows: List<TranslationRow>): List<RejectedTranslationDto> {
        val seen = mutableSetOf<String>()
        return rows.flatMap { row -> rejectionsOf(row, repeated = !seen.add(row.key)) }
    }

    private fun rejectionsOf(
        row: TranslationRow,
        repeated: Boolean,
    ): List<RejectedTranslationDto> {
        val translation = current[row.key]
        return when {
            repeated -> {
                listOf(rejected(row, DUPLICATE_KEY))
            }

            translation == null -> {
                listOf(rejected(row, UNKNOWN_KEY))
            }

            else -> {
                Language.entries
                    .filter { row.messages.of(it) != translation.messages().of(it).trim() }
                    .flatMap { rejectionsOf(row, it, translation.defaults()) }
            }
        }
    }

    private fun rejectionsOf(
        row: TranslationRow,
        language: Language,
        defaults: LocalizedText,
    ): List<RejectedTranslationDto> {
        val message = row.messages.of(language)
        return when {
            message.isEmpty() -> {
                if (defaults.has(language)) listOf(rejected(row, EMPTY_MESSAGE, language)) else emptyList()
            }

            message.length > LocalizedText.MAX_LENGTH -> {
                listOf(rejected(row, TOO_LONG, language, mapOf("max" to LocalizedText.MAX_LENGTH)))
            }

            !IcuMessages.isValid(message) -> {
                listOf(rejected(row, INVALID_MESSAGE, language))
            }

            else -> {
                val forms = IcuMessages.requiredPluralForms(language = language.code, message = message)
                val unknown = IcuMessages.placeholders(message) - IcuMessages.placeholders(defaults)
                listOfNotNull(
                    forms?.let { rejected(row, PLURAL_FORMS, language, mapOf("forms" to it)) },
                    unknown.takeIf { it.isNotEmpty() }?.let {
                        rejected(row, UNKNOWN_PLACEHOLDERS, language, mapOf("placeholders" to it.joinToString(", ")))
                    },
                )
            }
        }
    }

    private fun rejected(
        row: TranslationRow,
        code: String,
        language: Language? = null,
        args: Map<String, Any> = emptyMap(),
    ) = RejectedTranslationDto(row = row.number, key = row.key, language = language?.code, code = code, args = args)

    companion object {
        const val DUPLICATE_KEY = "errors.translation.import.duplicateKey"
        const val UNKNOWN_KEY = "errors.translation.import.unknownKey"
        const val EMPTY_MESSAGE = "errors.translation.import.emptyMessage"
        const val TOO_LONG = "errors.translation.import.tooLong"
        const val INVALID_MESSAGE = "errors.translation.import.invalidMessage"
        const val PLURAL_FORMS = "errors.translation.import.pluralForms"
        const val UNKNOWN_PLACEHOLDERS = "errors.translation.import.unknownPlaceholders"
    }
}
