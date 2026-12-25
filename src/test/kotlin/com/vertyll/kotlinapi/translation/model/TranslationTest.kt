package com.vertyll.kotlinapi.translation.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

class TranslationTest {
    private val now = Instant.parse("2026-01-01T00:00:00Z")

    @Test
    fun `new default replaces an untouched message`() {
        val translation = Translation("key", LocalizedText("A", "B"), now)

        translation.refreshDefaults(LocalizedText("C", "D"), now)

        assertEquals(LocalizedText("C", "D"), translation.messages())
    }

    @Test
    fun `override survives a new default until reset`() {
        val translation = Translation("key", LocalizedText("A", "B"), now)
        translation.customize(Language.PL, "X", now)

        translation.refreshDefaults(LocalizedText("C", "D"), now)
        assertTrue(translation.text(Language.PL).isOutdated())
        assertFalse(translation.text(Language.EN).isCustomized())
        assertEquals(LocalizedText("X", "D"), translation.messages())

        translation.reset(Language.PL, now)
        assertFalse(translation.text(Language.PL).isCustomized())
        assertEquals(LocalizedText("C", "D"), translation.messages())
    }

    @Test
    fun `customizing back to the default is not an override`() {
        val translation = Translation("key", LocalizedText("A", "B"), now)

        translation.customize(Language.PL, "A", now)

        assertFalse(translation.isIn(TranslationStatus.CUSTOMIZED))
    }

    @Test
    fun `an outdated override that is kept is written against the new default`() {
        val translation = Translation("key", LocalizedText("A", "B"), now)
        translation.customize(Language.PL, "X", now)
        translation.refreshDefaults(LocalizedText("C", "B"), now)
        assertEquals("A", translation.text(Language.PL).overriddenDefault)

        translation.customize(Language.PL, "X", now)

        assertFalse(translation.isIn(TranslationStatus.OUTDATED))
        assertTrue(translation.isIn(TranslationStatus.CUSTOMIZED))
    }

    @Test
    fun `an override the new default says too is none`() {
        val translation = Translation("key", LocalizedText("A", "B"), now)
        translation.customize(Language.PL, "C", now)

        translation.refreshDefaults(LocalizedText("C", "B"), now)

        assertFalse(translation.isIn(TranslationStatus.CUSTOMIZED))
    }
}
