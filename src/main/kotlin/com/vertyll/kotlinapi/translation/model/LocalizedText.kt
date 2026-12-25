package com.vertyll.kotlinapi.translation.model

/** A text in each language; an empty one is missing, and readers see its key until somebody fills it in. */
data class LocalizedText(
    val pl: String,
    val en: String,
) {
    fun of(language: Language): String =
        when (language) {
            Language.PL -> pl
            Language.EN -> en
        }

    fun has(language: Language): Boolean = of(language).isNotBlank()

    fun replacingDefaults(
        oldDefaults: LocalizedText,
        newDefaults: LocalizedText,
    ) = LocalizedText(
        pl = if (pl == oldDefaults.pl) newDefaults.pl else pl,
        en = if (en == oldDefaults.en) newDefaults.en else en,
    )

    fun trimmed() = LocalizedText(pl = pl.trim(), en = en.trim())

    companion object {
        const val MAX_LENGTH = 2000
    }
}
