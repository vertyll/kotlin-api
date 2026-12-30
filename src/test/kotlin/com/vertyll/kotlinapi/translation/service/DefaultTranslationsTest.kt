package com.vertyll.kotlinapi.translation.service

import com.vertyll.kotlinapi.common.exception.ErrorCode
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper

class DefaultTranslationsTest {
    @Test
    fun `shipped catalogue is complete and valid`() {
        val translations = DefaultTranslations.load(JsonMapper.builder().build())

        assertThat(translations.keys).containsAll(ErrorCode.entries.map { it.key })
    }
}
