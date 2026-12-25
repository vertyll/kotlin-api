package com.vertyll.kotlinapi.translation.controller

import com.vertyll.kotlinapi.translation.service.TranslationService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import tools.jackson.databind.json.JsonMapper

class TranslationControllerTest {
    private val service: TranslationService = mock()
    private val controller = TranslationController(service, JsonMapper.builder().build())

    @Test
    fun `the tag of the messages changes with them, and a client asks for it each time`() {
        whenever(service.messages("en"))
            .thenReturn(mapOf("a" to "A"))
            .thenReturn(mapOf("a" to "A"))
            .thenReturn(mapOf("a" to "B"))

        val first = controller.messages("en").headers

        assertEquals("no-cache", first.cacheControl)
        assertEquals(first.eTag, controller.messages("en").headers.eTag)
        assertNotEquals(first.eTag, controller.messages("en").headers.eTag)
    }
}
