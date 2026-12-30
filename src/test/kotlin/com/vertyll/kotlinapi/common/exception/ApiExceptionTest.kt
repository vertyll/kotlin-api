package com.vertyll.kotlinapi.common.exception

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ApiExceptionTest {
    @Test
    fun constructor_ShouldCarryCodeAndArgs() {
        val exception = ApiException(ErrorCode.USER_NOT_FOUND, mapOf("id" to 7))

        assertEquals(ErrorCode.USER_NOT_FOUND, exception.errorCode)
        assertEquals("errors.user.notFound", exception.message)
        assertEquals(mapOf("id" to 7), exception.args)
    }

    @Test
    fun args_ShouldDefaultToEmpty() {
        val exception = ApiException(ErrorCode.USER_NOT_FOUND)

        assertEquals(emptyMap<String, Any>(), exception.args)
    }
}
