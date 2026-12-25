package com.vertyll.kotlinapi.translation.model

/** What an administrator looks for in the catalogue; a translation is in a status when any of its languages is. */
enum class TranslationStatus {
    /** Without a message, so readers see the key. */
    MISSING,

    /** Worded differently from the default. */
    CUSTOMIZED,

    /** Worded differently from a default that has changed since. */
    OUTDATED,
}
