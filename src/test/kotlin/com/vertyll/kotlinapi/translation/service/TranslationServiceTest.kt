package com.vertyll.kotlinapi.translation.service

import com.vertyll.kotlinapi.common.exception.ApiException
import com.vertyll.kotlinapi.common.exception.ErrorCode
import com.vertyll.kotlinapi.translation.dto.RejectedTranslationDto
import com.vertyll.kotlinapi.translation.dto.TranslationImportResponseDto
import com.vertyll.kotlinapi.translation.model.Language
import com.vertyll.kotlinapi.translation.model.LocalizedText
import com.vertyll.kotlinapi.translation.model.Translation
import com.vertyll.kotlinapi.translation.model.TranslationStatus
import com.vertyll.kotlinapi.translation.repository.TranslationRepository
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.data.domain.Sort
import java.io.ByteArrayOutputStream
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Optional

class TranslationServiceTest {
    private val now = Instant.parse("2026-01-01T00:00:00Z")
    private val repository: TranslationRepository = mock()
    private val service = TranslationService(repository, Clock.fixed(now, ZoneOffset.UTC))

    private fun stored(
        key: String,
        pl: String,
        en: String,
    ) = Translation(key, LocalizedText(pl, en), now)

    @Test
    fun `messages returns one language keyed by message key`() {
        whenever(repository.findAll()).thenReturn(listOf(stored("b", "B", "b"), stored("a", "A", "a")))

        assertEquals(mapOf("a" to "a", "b" to "b"), service.messages("en"))
    }

    @Test
    fun `unknown language is not found`() {
        val ex = assertThrows<ApiException> { service.messages("de") }

        assertEquals(ErrorCode.TRANSLATION_LANGUAGE_NOT_FOUND, ex.errorCode)
    }

    @Test
    fun `update rejects invalid ICU and unknown arguments`() {
        whenever(repository.findById("greeting")).thenReturn(Optional.of(stored("greeting", "Cześć {name}", "Hi {name}")))

        val invalid = assertThrows<ApiException> { service.customize("greeting", "pl", "{name") }
        assertEquals(ErrorCode.TRANSLATION_INVALID_MESSAGE, invalid.errorCode)
        assertEquals(mapOf("language" to "pl"), invalid.args)

        val halfInflected =
            assertThrows<ApiException> {
                service.customize("greeting", "pl", "{name, plural, one {a} other {b}}")
            }
        assertEquals(ErrorCode.TRANSLATION_PLURAL_FORMS, halfInflected.errorCode)
        assertEquals(mapOf("language" to "pl", "forms" to "one, few, many, other"), halfInflected.args)

        val unknown = assertThrows<ApiException> { service.customize("greeting", "en", "Hi {user}") }
        assertEquals(ErrorCode.TRANSLATION_UNKNOWN_PLACEHOLDERS, unknown.errorCode)
        assertEquals(mapOf("language" to "en", "placeholders" to "user"), unknown.args)
    }

    @Test
    fun `update stores an override`() {
        whenever(repository.findById("greeting")).thenReturn(Optional.of(stored("greeting", "Cześć {name}", "Hi {name}")))

        val response = service.customize("greeting", "pl", "Witaj {name}")

        assertEquals(listOf(true, false), response.translations.map { it.customized })
        assertEquals(listOf("pl" to "Witaj {name}", "en" to "Hi {name}"), response.translations.map { it.language to it.text })
    }

    @Test
    fun `a message shipped in one language is filled in and the other still follows its default`() {
        val greeting = stored("greeting", "", "Hi {name}")
        whenever(repository.findAll()).thenReturn(listOf(greeting))
        whenever(repository.findById("greeting")).thenReturn(Optional.of(greeting))
        assertEquals(emptyMap<String, String>(), service.messages("pl"))
        assertEquals(TranslationImportResponseDto(updated = 0, unchanged = 1), imported(sheet(listOf("greeting", "", "Hi {name}"))))

        val misspelled = assertThrows<ApiException> { service.customize("greeting", "pl", "Cześć {imie}") }
        assertEquals(ErrorCode.TRANSLATION_UNKNOWN_PLACEHOLDERS, misspelled.errorCode)
        val emptied = assertThrows<ApiException> { service.customize("greeting", "pl", " ") }
        assertEquals(ErrorCode.TRANSLATION_EMPTY_MESSAGE, emptied.errorCode)
        service.customize("greeting", "pl", "Cześć {name}")
        service.synchronize(mapOf("greeting" to LocalizedText("", "Hello {name}")))

        assertEquals(LocalizedText("Cześć {name}", "Hello {name}"), greeting.messages())
        assertTrue(greeting.text(Language.PL).isCustomized())
    }

    @Test
    fun `the list is narrowed to a status, and an outdated override says what its default was`() {
        val greeting = stored("greeting", "Cześć", "Hi")
        val farewell = stored("farewell", "", "Bye")
        whenever(repository.findAll()).thenReturn(listOf(greeting, farewell))
        whenever(repository.findAll(Sort.by("key"))).thenReturn(listOf(farewell, greeting))
        greeting.customize(Language.PL, "Witaj", now)
        service.synchronize(mapOf("greeting" to LocalizedText("Hej", "Hi"), "farewell" to LocalizedText("", "Bye")))

        assertEquals(listOf("farewell"), service.findAll(TranslationStatus.MISSING).map { it.key })
        assertEquals(listOf("greeting"), service.findAll(TranslationStatus.OVERRIDDEN).map { it.key })
        val outdated = service.findAll(TranslationStatus.OUTDATED).single()
        assertEquals(listOf("Cześć", null), outdated.translations.map { it.overriddenDefault })
        assertEquals(2, service.findAll().size)
    }

    @Test
    fun `synchronize adds new keys and drops obsolete ones`() {
        val obsolete = stored("old", "O", "O")
        whenever(repository.findAll()).thenReturn(listOf(obsolete))

        service.synchronize(mapOf("new" to LocalizedText("N", "N")))

        val saved = argumentCaptor<Translation>()
        verify(repository).save(saved.capture())
        assertEquals("new", saved.firstValue.key)
        val deleted = argumentCaptor<Iterable<Translation>>()
        verify(repository).deleteAll(deleted.capture())
        assertEquals(listOf(obsolete), deleted.firstValue.toList())
    }

    @Test
    fun `unknown key is not found`() {
        whenever(repository.findById(any())).thenReturn(Optional.empty())

        val ex = assertThrows<ApiException> { service.reset("missing", "pl") }

        assertEquals(ErrorCode.TRANSLATION_NOT_FOUND, ex.errorCode)
    }

    @Test
    fun `an exported file is imported without a change`() {
        val greeting = stored("greeting", "Cześć {name}", "Hi {name}")
        whenever(repository.findAll()).thenReturn(listOf(greeting))
        whenever(repository.findAll(Sort.by("key"))).thenReturn(listOf(greeting))

        val response = imported(service.exportSpreadsheet())

        assertEquals(TranslationImportResponseDto(updated = 0, unchanged = 1), response)
        assertFalse(greeting.isIn(TranslationStatus.OVERRIDDEN))
    }

    @Test
    fun `an import overrides the messages that differ`() {
        val greeting = stored("greeting", "Cześć {name}", "Hi {name}")
        whenever(repository.findAll()).thenReturn(listOf(greeting))

        val response = imported(sheet(listOf("greeting", "Witaj {name}", "Hello {name}")))

        assertEquals(TranslationImportResponseDto(updated = 1, unchanged = 0), response)
        assertEquals(LocalizedText("Witaj {name}", "Hello {name}"), greeting.messages())
    }

    @Test
    fun `one error keeps the whole file out, and every error is listed with its row, key and language`() {
        val greeting = stored("greeting", "Cześć {name}", "Hi {name}")
        val farewell = stored("farewell", "Pa", "Bye")
        whenever(repository.findAll()).thenReturn(listOf(greeting, farewell))
        val file =
            sheet(
                listOf("farewell", "Do widzenia", "Goodbye"),
                listOf("greeting", "Witaj {name", "{n, plural, one {#} few {#} other {#}}"),
                listOf("no.such.key", "Nowy", "New"),
                listOf("farewell", "", "a".repeat(LocalizedText.MAX_LENGTH + 1)),
            )

        val refused = assertThrows<ApiException> { imported(file) }

        assertEquals(ErrorCode.TRANSLATION_IMPORT_REJECTED, refused.errorCode)
        assertEquals(5, refused.args["count"])
        assertEquals(
            listOf(
                RejectedTranslationDto(3, "greeting", "pl", TranslationImportCheck.INVALID_MESSAGE, emptyMap()),
                RejectedTranslationDto(3, "greeting", "en", TranslationImportCheck.PLURAL_FORMS, mapOf("forms" to "one, other")),
                RejectedTranslationDto(3, "greeting", "en", TranslationImportCheck.UNKNOWN_PLACEHOLDERS, mapOf("placeholders" to "n")),
                RejectedTranslationDto(4, "no.such.key", null, TranslationImportCheck.UNKNOWN_KEY, emptyMap()),
                RejectedTranslationDto(5, "farewell", null, TranslationImportCheck.DUPLICATE_KEY, emptyMap()),
            ),
            refused.args["rejections"],
        )
        assertEquals(LocalizedText("Pa", "Bye"), farewell.messages())
    }

    @Test
    fun `a missing and a too long message are refused`() {
        whenever(repository.findAll()).thenReturn(listOf(stored("farewell", "Pa", "Bye")))
        val file = sheet(listOf("farewell", "", "a".repeat(LocalizedText.MAX_LENGTH + 1)))

        val refused = assertThrows<ApiException> { imported(file) }

        assertEquals(
            listOf(
                RejectedTranslationDto(2, "farewell", "pl", TranslationImportCheck.EMPTY_MESSAGE, emptyMap()),
                RejectedTranslationDto(2, "farewell", "en", TranslationImportCheck.TOO_LONG, mapOf("max" to LocalizedText.MAX_LENGTH)),
            ),
            refused.args["rejections"],
        )
    }

    @Test
    fun `a file without the columns, or that is no spreadsheet, is refused`() {
        val wrongColumns = assertThrows<ApiException> { imported(workbook(listOf("key", "pl"))) }
        assertEquals(ErrorCode.TRANSLATION_IMPORT_INVALID_HEADER, wrongColumns.errorCode)
        assertEquals(mapOf("expected" to "key, pl, en"), wrongColumns.args)

        val text = assertThrows<ApiException> { imported("key;pl;en".toByteArray()) }
        assertEquals(ErrorCode.TRANSLATION_IMPORT_INVALID_FILE, text.errorCode)
    }

    private fun imported(file: ByteArray) = file.inputStream().use(service::importSpreadsheet)

    private fun sheet(vararg rows: List<String>): ByteArray = workbook(listOf("key", "pl", "en"), *rows)

    private fun workbook(vararg rows: List<String>): ByteArray =
        XSSFWorkbook().use { workbook ->
            val sheet = workbook.createSheet()
            rows.forEachIndexed { number, cells ->
                val row = sheet.createRow(number)
                cells.forEachIndexed { column, text -> row.createCell(column).setCellValue(text) }
            }
            ByteArrayOutputStream().also(workbook::write).toByteArray()
        }
}
