package com.vertyll.kotlinapi.common.exception

class ApiException(
    val errorCode: ErrorCode,
    val args: Map<String, Any> = emptyMap(),
    cause: Throwable? = null,
) : RuntimeException(errorCode.key, cause)
