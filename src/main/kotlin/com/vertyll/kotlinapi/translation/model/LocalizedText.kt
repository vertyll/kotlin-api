package com.vertyll.kotlinapi.translation.model

data class LocalizedText(
    val pl: String,
    val en: String,
) {
    fun of(language: Language): String =
        when (language) {
            Language.PL -> pl
            Language.EN -> en
        }

    fun trimmed() = LocalizedText(pl = pl.trim(), en = en.trim())

    companion object {
        const val MAX_LENGTH = 2000
    }
}
