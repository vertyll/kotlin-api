package com.vertyll.kotlinapi.translation.service

import com.vertyll.kotlinapi.common.exception.ApiException
import com.vertyll.kotlinapi.translation.model.Language
import com.vertyll.kotlinapi.translation.model.LocalizedText
import com.vertyll.kotlinapi.translation.model.Translation
import org.apache.poi.ooxml.POIXMLException
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.Row
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.ss.usermodel.Workbook
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.springframework.http.HttpStatus
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/** The catalogue as a sheet a translator edits: a row per key, a column per language. */
object TranslationSpreadsheet {
    const val CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    const val FILE_NAME = "translations.xlsx"
    const val INVALID_FILE = "errors.translation.import.invalidFile"
    const val INVALID_HEADER = "errors.translation.import.invalidHeader"

    private const val SHEET_NAME = "translations"
    private const val KEY_COLUMN = 0
    private const val KEY_COLUMN_WIDTH = 50 * 256
    private const val MESSAGE_COLUMN_WIDTH = 80 * 256
    private val HEADERS = listOf("key") + Language.entries.map { it.code }

    fun write(translations: List<Translation>): ByteArray =
        XSSFWorkbook().use { workbook ->
            val sheet = workbook.createSheet(SHEET_NAME)
            writeHeader(workbook, sheet)
            translations.forEachIndexed { index, translation ->
                val row = sheet.createRow(index + 1)
                row.createCell(KEY_COLUMN).setCellValue(translation.key)
                Language.entries.forEach { row.createCell(columnOf(it)).setCellValue(translation.messages().of(it)) }
            }
            ByteArrayOutputStream().also(workbook::write).toByteArray()
        }

    fun read(input: InputStream): List<TranslationRow> =
        open(input).use { workbook ->
            val formatter = DataFormatter()
            val sheet = workbook.getSheetAt(0)
            requireHeader(sheet.getRow(0), formatter)
            sheet
                .asSequence()
                .drop(1)
                .map { row -> toTranslationRow(row, formatter) }
                .filter { row -> row.key.isNotEmpty() || Language.entries.any { row.messages.of(it).isNotEmpty() } }
                .toList()
        }

    private fun writeHeader(
        workbook: Workbook,
        sheet: Sheet,
    ) {
        val boldFont = workbook.createFont().apply { bold = true }
        val boldStyle = workbook.createCellStyle().apply { setFont(boldFont) }
        val header = sheet.createRow(0)
        HEADERS.forEachIndexed { column, name ->
            header.createCell(column).apply {
                setCellValue(name)
                cellStyle = boldStyle
            }
            sheet.setColumnWidth(column, if (column == KEY_COLUMN) KEY_COLUMN_WIDTH else MESSAGE_COLUMN_WIDTH)
        }
        sheet.createFreezePane(1, 1)
    }

    private fun open(input: InputStream): Workbook =
        try {
            XSSFWorkbook(input)
        } catch (e: IOException) {
            throw invalidFile(e)
        } catch (e: IllegalArgumentException) {
            throw invalidFile(e)
        } catch (e: POIXMLException) {
            throw invalidFile(e)
        }

    private fun invalidFile(cause: Exception) = ApiException(INVALID_FILE, HttpStatus.BAD_REQUEST, cause = cause)

    private fun requireHeader(
        row: Row?,
        formatter: DataFormatter,
    ) {
        if (row == null || HEADERS.indices.map { textAt(row, it, formatter) } != HEADERS) {
            throw ApiException(INVALID_HEADER, HttpStatus.BAD_REQUEST, mapOf("expected" to HEADERS.joinToString(", ")))
        }
    }

    private fun toTranslationRow(
        row: Row,
        formatter: DataFormatter,
    ) = TranslationRow(
        number = row.rowNum + 1,
        key = textAt(row, KEY_COLUMN, formatter),
        messages =
            LocalizedText(
                pl = textAt(row, columnOf(Language.PL), formatter),
                en = textAt(row, columnOf(Language.EN), formatter),
            ),
    )

    private fun textAt(
        row: Row,
        column: Int,
        formatter: DataFormatter,
    ): String = row.getCell(column)?.let { formatter.formatCellValue(it).trim() }.orEmpty()

    private fun columnOf(language: Language): Int = HEADERS.indexOf(language.code)
}
