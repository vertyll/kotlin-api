package com.vertyll.kotlinapi.auth

data class SessionResponseDto(
    val user: User,
    val roles: Set<String>,
) {
    companion object {
        fun from(identity: KeycloakIdentity): SessionResponseDto =
            SessionResponseDto(user = User(id = identity.keycloakId, email = identity.email), roles = identity.roles)
    }

    data class User(
        val id: String,
        val email: String,
    )
}
