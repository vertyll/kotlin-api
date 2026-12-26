package com.vertyll.kotlinapi.user.dto

data class UserResponseDto(
    val id: String,
    val keycloakId: String,
    val username: String,
    val email: String,
    val roles: Set<String>,
)
