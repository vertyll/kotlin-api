package com.vertyll.kotlinapi.common.exception

import org.springframework.http.HttpStatus

/**
 * Every kind of refusal: its status and its code, the [key] of its text in the translation catalogue. One that says no
 * more than its status is an [ofStatus]; each of the others is described in `docs/problems.md`.
 */
enum class ErrorCode(
    val status: HttpStatus,
    val key: String,
    val ofStatus: Boolean = false,
) {
    BAD_REQUEST(HttpStatus.BAD_REQUEST, "errors.common.badRequest", ofStatus = true),
    NOT_FOUND(HttpStatus.NOT_FOUND, "errors.common.notFound", ofStatus = true),
    UNEXPECTED(HttpStatus.INTERNAL_SERVER_ERROR, "errors.common.unexpected", ofStatus = true),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "errors.auth.accessDenied", ofStatus = true),
    AUTHENTICATION_REQUIRED(HttpStatus.UNAUTHORIZED, "errors.auth.authenticationRequired", ofStatus = true),
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "errors.common.validationFailed"),

    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "errors.user.notFound"),

    TRANSLATION_NOT_FOUND(HttpStatus.NOT_FOUND, "errors.translation.notFound"),
    TRANSLATION_LANGUAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "errors.translation.languageNotFound"),
    TRANSLATION_EMPTY_MESSAGE(HttpStatus.BAD_REQUEST, "errors.translation.emptyMessage"),
    TRANSLATION_INVALID_MESSAGE(HttpStatus.BAD_REQUEST, "errors.translation.invalidMessage"),
    TRANSLATION_PLURAL_FORMS(HttpStatus.BAD_REQUEST, "errors.translation.pluralForms"),
    TRANSLATION_UNKNOWN_PLACEHOLDERS(HttpStatus.BAD_REQUEST, "errors.translation.unknownPlaceholders"),
    TRANSLATION_IMPORT_REJECTED(HttpStatus.BAD_REQUEST, "errors.translation.import.rejected"),
    TRANSLATION_IMPORT_INVALID_FILE(HttpStatus.BAD_REQUEST, "errors.translation.import.invalidFile"),
    TRANSLATION_IMPORT_INVALID_HEADER(HttpStatus.BAD_REQUEST, "errors.translation.import.invalidHeader"),
}
