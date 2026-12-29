package com.vertyll.kotlinapi.translation.model

import jakarta.persistence.AttributeOverride
import jakarta.persistence.Column
import jakarta.persistence.Embedded
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

/**
 * One catalogue entry: the message clients render and the shipped default it falls back to.
 * Each language is overridden on its own, and an override survives a new default until it is reset.
 */
@Entity
@Table(name = "translation")
class Translation(
    @Id
    @Column(name = "message_key", nullable = false, updatable = false)
    val key: String,
    defaults: LocalizedText,
    now: Instant,
) {
    @Embedded
    @AttributeOverride(name = "message", column = Column(name = "message_pl", nullable = false))
    @AttributeOverride(name = "defaultMessage", column = Column(name = "default_pl", nullable = false))
    @AttributeOverride(name = "overriddenDefault", column = Column(name = "overridden_default_pl"))
    private val pl: TranslationText = TranslationText(defaults.pl)

    @Embedded
    @AttributeOverride(name = "message", column = Column(name = "message_en", nullable = false))
    @AttributeOverride(name = "defaultMessage", column = Column(name = "default_en", nullable = false))
    @AttributeOverride(name = "overriddenDefault", column = Column(name = "overridden_default_en"))
    private val en: TranslationText = TranslationText(defaults.en)

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = now
        protected set

    fun text(language: Language): TranslationText =
        when (language) {
            Language.PL -> pl
            Language.EN -> en
        }

    fun messages(): LocalizedText = LocalizedText(pl = pl.message, en = en.message)

    fun defaults(): LocalizedText = LocalizedText(pl = pl.defaultMessage, en = en.defaultMessage)

    fun isIn(status: TranslationStatus): Boolean =
        Language.entries.map(::text).any { text ->
            when (status) {
                TranslationStatus.MISSING -> text.message.isBlank()
                TranslationStatus.OVERRIDDEN -> text.isCustomized()
                TranslationStatus.OUTDATED -> text.isOutdated()
            }
        }

    fun refreshDefaults(
        newDefaults: LocalizedText,
        now: Instant,
    ) {
        if (newDefaults == defaults()) {
            return
        }
        Language.entries.forEach { text(it).refreshDefault(newDefaults.of(it)) }
        updatedAt = now
    }

    fun customize(
        language: Language,
        message: String,
        now: Instant,
    ) {
        text(language).customize(message)
        updatedAt = now
    }

    fun reset(
        language: Language,
        now: Instant,
    ) {
        text(language).reset()
        updatedAt = now
    }
}
