package com.vertyll.kotlinapi.common.dto

/** A whole list, in an object so that a page or a total can be added without breaking a client. */
data class ListResponseDto<T>(
    val items: List<T>,
)
