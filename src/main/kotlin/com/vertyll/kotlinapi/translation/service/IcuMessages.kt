package com.vertyll.kotlinapi.translation.service

import com.ibm.icu.text.MessageFormat
import com.ibm.icu.text.MessagePattern
import com.ibm.icu.text.PluralRules
import com.ibm.icu.text.PluralRules.PluralType
import com.vertyll.kotlinapi.translation.model.Language
import com.vertyll.kotlinapi.translation.model.LocalizedText
import java.util.Locale

/**
 * ICU MessageFormat syntax checks. Messages are rendered by clients; the server only makes sure
 * an edited message parses and asks for no argument the code never supplies.
 */
object IcuMessages {
    private val PLURAL_FORMS = listOf("zero", "one", "two", "few", "many", "other")

    fun isValid(message: String): Boolean =
        try {
            MessageFormat(message)
            true
        } catch (ignored: IllegalArgumentException) {
            false
        }

    fun placeholders(message: String): Set<String> {
        val pattern = MessagePattern(message)
        return (0 until pattern.countParts())
            .map(pattern::getPart)
            .filter { it.type == MessagePattern.Part.Type.ARG_NAME }
            .mapTo(sortedSetOf()) { pattern.getSubstring(it) }
    }

    /** The code fills in the same ones whatever the language, so those of both are known in each. */
    fun placeholders(text: LocalizedText): Set<String> = Language.entries.flatMapTo(sortedSetOf()) { placeholders(text.of(it)) }

    /**
     * The forms a plural of the message must have, when it has others, such as `few` without `many` in Polish, or
     * `null` when every plural is right. A plural of `other` alone is right too: its wording does not depend on the
     * number.
     */
    fun requiredPluralForms(
        language: String,
        message: String,
    ): String? {
        val pattern = MessagePattern(message)
        return (0 until pattern.countParts())
            .asSequence()
            .filter { pattern.getPart(it).run { type == MessagePattern.Part.Type.ARG_START && argType.hasPluralStyle() } }
            .firstNotNullOfOrNull { start ->
                val required = formsIn(language = language, plural = pattern.getPart(start).argType)
                val used = pattern.formsFrom(start)
                required.joinToString(", ").takeUnless { used == setOf(PluralRules.KEYWORD_OTHER) || used == required.toSet() }
            }
    }

    private fun formsIn(
        language: String,
        plural: MessagePattern.ArgType,
    ): List<String> {
        val type = if (plural == MessagePattern.ArgType.SELECTORDINAL) PluralType.ORDINAL else PluralType.CARDINAL
        val forms: Set<String> = PluralRules.forLocale(Locale.forLanguageTag(language), type).keywords
        return PLURAL_FORMS.filter { it in forms }
    }

    // The forms written out in the plural that starts at the part, without exact numbers such as =0.
    private fun MessagePattern.formsFrom(start: Int): Set<String> =
        generateSequence(start + 1) { index ->
            val end = if (getPart(index).type == MessagePattern.Part.Type.MSG_START) getLimitPartIndex(index) else index
            end + 1
        }.takeWhile { it < getLimitPartIndex(start) }
            .map { getPart(it) }
            .filter { it.type == MessagePattern.Part.Type.ARG_SELECTOR }
            .map { getSubstring(it) }
            .filterNot { it.startsWith("=") }
            .toSet()
}
