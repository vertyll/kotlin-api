package com.vertyll.kotlinapi.common.exception

import jakarta.validation.ConstraintViolation
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.security.access.AccessDeniedException
import org.springframework.validation.FieldError
import org.springframework.web.ErrorResponse
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import tools.jackson.module.kotlin.KotlinInvalidNullException

@RestControllerAdvice
class GlobalExceptionHandler {
    private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    @ExceptionHandler(ApiException::class)
    fun handleApiException(ex: ApiException): ProblemDetail = Problems.of(ex.status, ex.messageKey, ex.args)

    /**
     * Lists each rejected field's keys; a constraint's own attributes (`min`, `max`, …) become that
     * field's ICU arguments, keyed by field since two fields may share a rule with different limits.
     */
    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidationException(ex: MethodArgumentNotValidException): ProblemDetail {
        val errors = linkedMapOf<String, MutableList<String>>()
        val args = linkedMapOf<String, MutableMap<String, Any>>()
        ex.bindingResult.fieldErrors.forEach { error ->
            val field = nameInJson(error.field)
            errors.getOrPut(field) { mutableListOf() }.add(error.defaultMessage ?: INVALID_VALUE)
            val attributes = constraintArguments(error)
            if (attributes.isNotEmpty()) {
                args.getOrPut(field) { linkedMapOf() }.putAll(attributes)
            }
        }
        return Problems.of(HttpStatus.BAD_REQUEST, VALIDATION_FAILED, args).apply {
            setProperty(Problems.ERRORS_PROPERTY, errors)
        }
    }

    private fun nameInJson(field: String): String = field.replace(WORD_START, "_").lowercase()

    private fun constraintArguments(error: FieldError): Map<String, Any> =
        if (error.contains(ConstraintViolation::class.java)) {
            error
                .unwrap(ConstraintViolation::class.java)
                .constraintDescriptor.attributes
                .filterKeys { it !in CONSTRAINT_METADATA }
        } else {
            emptyMap()
        }

    /** A path whose identifier is no identifier leads to nothing, as one of an entry that does not exist. */
    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun handleTypeMismatch(ex: MethodArgumentTypeMismatchException): ProblemDetail =
        if (ex.parameter.hasParameterAnnotation(PathVariable::class.java)) {
            Problems.of(HttpStatus.NOT_FOUND, NOT_FOUND)
        } else {
            handleUnreadableRequest(ex)
        }

    /**
     * A required field left out, or `null`, stops the body from being read, as a non-null type holds
     * neither; it is named like a field the validation rejects.
     */
    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadableBody(ex: HttpMessageNotReadableException): ProblemDetail {
        val missing = (ex.cause as? KotlinInvalidNullException)?.path?.mapNotNull { it.propertyName }.orEmpty()
        if (missing.isEmpty()) {
            return handleUnreadableRequest(ex)
        }
        return Problems.of(HttpStatus.BAD_REQUEST, VALIDATION_FAILED).apply {
            setProperty(Problems.ERRORS_PROPERTY, mapOf(missing.joinToString(".") to listOf(INVALID_VALUE)))
        }
    }

    private fun handleUnreadableRequest(ex: Exception): ProblemDetail {
        log.debug("Unreadable request: {}", ex.message)
        return Problems.of(HttpStatus.BAD_REQUEST, BAD_REQUEST)
    }

    @ExceptionHandler(AccessDeniedException::class)
    fun handleAccessDeniedException(): ProblemDetail = Problems.of(HttpStatus.FORBIDDEN, ACCESS_DENIED)

    /**
     * Spring's own failures — an unknown path, an unsupported method — already carry the status
     * they deserve and a document of their own, so they pass through untouched; only what nothing
     * recognized becomes a `500`.
     */
    @ExceptionHandler(Exception::class)
    fun handleException(ex: Exception): ProblemDetail {
        if (ex is ErrorResponse) {
            return ex.body
        }
        log.error("Unhandled exception", ex)
        return Problems.of(HttpStatus.INTERNAL_SERVER_ERROR, UNEXPECTED)
    }

    companion object {
        const val VALIDATION_FAILED = "errors.common.validationFailed"
        const val BAD_REQUEST = "errors.common.badRequest"
        const val NOT_FOUND = "errors.common.notFound"
        const val UNEXPECTED = "errors.common.unexpected"
        const val INVALID_VALUE = "validation.invalid"
        const val ACCESS_DENIED = "errors.auth.accessDenied"
        private val WORD_START = Regex("(?<=[a-z0-9])(?=[A-Z])")
        private val CONSTRAINT_METADATA = setOf("message", "groups", "payload")
    }
}
