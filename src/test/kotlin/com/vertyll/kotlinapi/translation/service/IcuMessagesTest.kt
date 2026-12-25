package com.vertyll.kotlinapi.translation.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class IcuMessagesTest {
    @Test
    fun `accepts plural and collects nested arguments`() {
        val message = "{max, plural, one {# znak} few {# znaki} many {# znaków} other {# znaku}} dla {name}"

        assertTrue(IcuMessages.isValid(message))
        assertEquals(setOf("max", "name"), IcuMessages.placeholders(message))
    }

    @Test
    fun `rejects broken syntax`() {
        assertFalse(IcuMessages.isValid("{max, plural, one {# znak}"))
    }

    @Test
    fun `asks for every plural form of the language, or for other alone`() {
        fun formsOf(
            language: String,
            message: String,
        ) = IcuMessages.requiredPluralForms(language = language, message = message)

        assertEquals("one, few, many, other", formsOf("pl", "{count, plural, one {#} other {#}}"))
        assertEquals("one, few, many, other", formsOf("pl", "{sex, select, other {{count, plural, one {#} other {#}}}}"))
        assertEquals("one, other", formsOf("en", "{count, plural, one {#} fwe {#} other {#}}"))
        assertEquals("one, two, few, other", formsOf("en", "{place, selectordinal, one {#st} other {#th}}"))
        assertNull(formsOf("pl", "{count, plural, =0 {none} one {#} few {#} many {#} other {#}}"))
        assertNull(formsOf("pl", "{count, plural, =0 {none} other {(#)}}"))
    }
}
