package com.vertyll.kotlinapi.config

import io.swagger.v3.core.converter.AnnotatedType
import io.swagger.v3.core.converter.ModelConverters
import io.swagger.v3.oas.models.media.Schema
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class OpenEnumerationsTest {
    private enum class Kind { TASK, BUG }

    private enum class State { OPEN, DONE }

    private data class Task(
        val kind: Kind,
        val kinds: List<Kind>,
        val state: State,
    )

    private val properties: Map<String, Schema<*>> =
        ModelConverters(true)
            .apply { addConverter(OpenEnumerations(Kind::class)) }
            .resolveAsResolvedSchema(AnnotatedType(Task::class.java))
            .schema.properties

    @Test
    fun `an open enumeration lists its values as examples and says there may be more`() {
        for (kind in listOf(properties.getValue("kind"), properties.getValue("kinds").items)) {
            assertThat(kind.enum).isNull()
            assertThat(kind.examples).isEqualTo(listOf("TASK", "BUG"))
            assertThat(kind.description).isEqualTo("Extensible enum.")
        }
    }

    @Test
    fun `any other enumeration stays closed`() {
        val state = properties.getValue("state")

        assertThat(state.enum).isEqualTo(listOf("OPEN", "DONE"))
        assertThat(state.examples).isNull()
    }
}
