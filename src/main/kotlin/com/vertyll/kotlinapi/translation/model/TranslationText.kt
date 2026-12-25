package com.vertyll.kotlinapi.translation.model

import jakarta.persistence.Column
import jakarta.persistence.Embeddable

/** One language of a translation: what clients render, and the default the application ships it with. */
@Embeddable
class TranslationText(
    default: String,
) {
    @Column(nullable = false)
    var message: String = default
        protected set

    @Column(nullable = false)
    var defaultMessage: String = default
        protected set

    /** The default the message was written against; none while the message follows its default. */
    var overriddenDefault: String? = null
        protected set

    fun isCustomized(): Boolean = overriddenDefault != null

    /** Whether the application ships another default than the one the message was written against. */
    fun isOutdated(): Boolean = isCustomized() && overriddenDefault != defaultMessage

    /** The same message again is one written against the present default. */
    fun customize(newMessage: String) {
        message = newMessage
        overriddenDefault = defaultMessage.takeIf { it != newMessage }
    }

    fun reset() {
        customize(defaultMessage)
    }

    /** A message nobody has worded differently follows its default; one somebody has stays, against the old default. */
    fun refreshDefault(newDefault: String) {
        defaultMessage = newDefault
        if (!isCustomized() || message == newDefault) {
            reset()
        }
    }
}
