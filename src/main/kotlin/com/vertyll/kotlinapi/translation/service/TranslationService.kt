package com.vertyll.kotlinapi.translation.service

import com.vertyll.kotlinapi.common.exception.ApiException
import com.vertyll.kotlinapi.translation.dto.TranslationImportResponseDto
import com.vertyll.kotlinapi.translation.dto.TranslationResponseDto
import com.vertyll.kotlinapi.translation.model.Language
import com.vertyll.kotlinapi.translation.model.LocalizedText
import com.vertyll.kotlinapi.translation.model.Translation
import com.vertyll.kotlinapi.translation.model.TranslationStatus
import com.vertyll.kotlinapi.translation.repository.TranslationRepository
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.io.InputStream
import java.time.Clock
import java.time.Instant

@Service
class TranslationService(
    private val repository: TranslationRepository,
    private val clock: Clock,
) {
    @Transactional(readOnly = true)
    fun messages(languageCode: String): Map<String, String> {
        val language = languageOf(languageCode)
        return repository
            .findAll()
            .filter { it.messages().has(language) }
            .associateTo(sortedMapOf()) { it.key to it.messages().of(language) }
    }

    @Transactional(readOnly = true)
    fun findAll(status: TranslationStatus? = null): List<TranslationResponseDto> =
        repository
            .findAll(Sort.by("key"))
            .filter { status == null || it.isIn(status) }
            .map(TranslationResponseDto::of)

    /** Words the text of one language; an empty one is not kept, since a text is given up by resetting it. */
    @Transactional
    fun customize(
        key: String,
        languageCode: String,
        message: String,
    ): TranslationResponseDto {
        val language = languageOf(languageCode)
        val translation = find(key)
        if (message.isBlank()) {
            throw refused(EMPTY_MESSAGE, language)
        }
        if (!IcuMessages.isValid(message)) {
            throw refused(INVALID_MESSAGE, language)
        }
        IcuMessages.requiredPluralForms(language = language.code, message = message)?.let { forms ->
            throw refused(PLURAL_FORMS, language, "forms" to forms)
        }
        val unknown = IcuMessages.placeholders(message) - IcuMessages.placeholders(translation.defaults())
        if (unknown.isNotEmpty()) {
            throw refused(UNKNOWN_PLACEHOLDERS, language, "placeholders" to unknown.joinToString(", "))
        }
        translation.customize(language, message, Instant.now(clock))
        return TranslationResponseDto.of(translation)
    }

    @Transactional
    fun reset(
        key: String,
        languageCode: String,
    ): TranslationResponseDto {
        val language = languageOf(languageCode)
        return TranslationResponseDto.of(find(key).apply { reset(language, Instant.now(clock)) })
    }

    @Transactional(readOnly = true)
    fun exportSpreadsheet(): ByteArray = TranslationSpreadsheet.write(repository.findAll(Sort.by("key")))

    /**
     * Takes the texts of the file, all of them or, when anything in it is wrong, none. Those that differ are
     * worded anew, so an outdated one is not taken for one kept on purpose.
     */
    @Transactional
    fun importSpreadsheet(input: InputStream): TranslationImportResponseDto {
        val rows = TranslationSpreadsheet.read(input)
        val current = repository.findAll().associateBy { it.key }
        val rejections = TranslationImportCheck(current).rejectionsOf(rows)
        if (rejections.isNotEmpty()) {
            throw ApiException(
                IMPORT_REJECTED,
                HttpStatus.BAD_REQUEST,
                mapOf("count" to rejections.size, "rejections" to rejections),
            )
        }
        val now = Instant.now(clock)
        val changed = rows.filter { it.messages != current.getValue(it.key).messages().trimmed() }
        changed.forEach { replaceTextsThatDiffer(current.getValue(it.key), it.messages, now) }
        return TranslationImportResponseDto(updated = changed.size, unchanged = rows.size - changed.size)
    }

    /**
     * Brings the stored catalogue in line with the shipped defaults: adds new keys, adopts changed
     * defaults and drops keys the code no longer uses.
     */
    @Transactional
    fun synchronize(defaults: Map<String, LocalizedText>) {
        val now = Instant.now(clock)
        val existing = repository.findAll().associateByTo(mutableMapOf()) { it.key }
        defaults.forEach { (key, text) ->
            val translation = existing.remove(key)
            if (translation == null) {
                repository.save(Translation(key, text, now))
            } else {
                translation.refreshDefaults(text, now)
            }
        }
        repository.deleteAll(existing.values)
    }

    private fun replaceTextsThatDiffer(
        translation: Translation,
        messages: LocalizedText,
        now: Instant,
    ) {
        Language.entries
            .filter { messages.of(it) != translation.messages().trimmed().of(it) }
            .forEach { translation.customize(it, messages.of(it), now) }
    }

    private fun refused(
        code: String,
        language: Language,
        vararg args: Pair<String, Any>,
    ) = ApiException(code, HttpStatus.BAD_REQUEST, mapOf(LANGUAGE to language.code, *args))

    private fun languageOf(code: String): Language = Language.fromCode(code) ?: throw ApiException(LANGUAGE_NOT_FOUND, HttpStatus.NOT_FOUND)

    private fun find(key: String): Translation =
        repository.findById(key).orElseThrow { ApiException(TRANSLATION_NOT_FOUND, HttpStatus.NOT_FOUND) }

    companion object {
        const val TRANSLATION_NOT_FOUND = "errors.translation.notFound"
        const val LANGUAGE_NOT_FOUND = "errors.translation.languageNotFound"
        const val IMPORT_REJECTED = "errors.translation.import.rejected"
        const val EMPTY_MESSAGE = "errors.translation.emptyMessage"
        const val INVALID_MESSAGE = "errors.translation.invalidMessage"
        private const val LANGUAGE = "language"
        const val PLURAL_FORMS = "errors.translation.pluralForms"
        const val UNKNOWN_PLACEHOLDERS = "errors.translation.unknownPlaceholders"
    }
}
