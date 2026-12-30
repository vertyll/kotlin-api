package com.vertyll.kotlinapi.common.exception

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.core.io.ClassPathResource
import org.springframework.http.HttpStatus
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.readValue
import java.net.URI
import java.nio.file.Path
import kotlin.io.path.readLines

class ProblemsTest {
    @Test
    fun `a kind of problem has the address of its description`() {
        val problem = Problems.of(HttpStatus.BAD_REQUEST, "errors.translation.emptyMessage")

        assertThat(problem.type)
            .isEqualTo(
                URI.create("https://github.com/vertyll/kotlin-api/blob/main/docs/problems.md#translation-empty-message"),
            )
        assertThat(problem.title).isEqualTo("Translation empty message")
    }

    @Test
    fun `what the status says has no type of its own`() {
        val problem = Problems.of(HttpStatus.NOT_FOUND, Problems.NOT_FOUND)

        assertThat(problem.type).isNull()
        assertThat(problem.title).isEqualTo("Not Found")
    }

    @Test
    fun `every kind of problem is described`() {
        val described =
            Path
                .of("docs/problems.md")
                .readLines()
                .filter { it.startsWith(HEADING) }
                .map { it.removePrefix(HEADING) }
        val catalog = JsonMapper.shared().readValue<Map<String, String>>(ClassPathResource("i18n/en.json").inputStream)

        val kinds =
            catalog.keys
                .asSequence()
                .filter { it.startsWith("errors.") }
                .filter { ".import." !in it || it.substringAfterLast('.') in IMPORT_CODES_OF_A_WHOLE_FILE }
                .map { Problems.of(HttpStatus.BAD_REQUEST, it) }
                .filter { it.type != null }
                .map { it.title }
                .toList()

        assertThat(described).containsExactlyInAnyOrderElementsOf(kinds)
    }

    companion object {
        private const val HEADING = "## "

        private val IMPORT_CODES_OF_A_WHOLE_FILE = setOf("rejected", "invalidFile", "invalidHeader")
    }
}
