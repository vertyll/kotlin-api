package com.vertyll.kotlinapi.common.exception

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.net.URI
import java.nio.file.Path
import kotlin.io.path.readLines

class ProblemsTest {
    @Test
    fun `a kind of problem has the address of its description`() {
        val problem = Problems.of(ErrorCode.TRANSLATION_EMPTY_MESSAGE)

        assertThat(problem.type)
            .isEqualTo(
                URI.create("https://github.com/vertyll/kotlin-api/blob/main/docs/problems.md#translation-empty-message"),
            )
        assertThat(problem.title).isEqualTo("Translation empty message")
    }

    @Test
    fun `what the status says has no type of its own`() {
        val problem = Problems.of(ErrorCode.NOT_FOUND)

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

        assertThat(described).containsExactlyInAnyOrderElementsOf(ErrorCode.entries.filterNot { it.ofStatus }.map { Problems.titleOf(it) })
    }

    companion object {
        private const val HEADING = "## "
    }
}
