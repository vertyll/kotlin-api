package com.vertyll.kotlinapi.common.exception

import org.springframework.http.HttpStatusCode
import org.springframework.http.ProblemDetail
import java.net.URI

/**
 * Builds the problem document (RFC 9457) every refusal is answered with.
 *
 * `code` carries a key of the translation catalogue rather than prose, and `args` the ICU arguments for it; the client
 * renders the message in its reader's language. A kind of problem has a type, the address of its description in
 * `docs/problems.md`, and a title, both made from its code. A problem that says no more than its status has neither:
 * its type is then `about:blank`.
 */
object Problems {
    const val CODE_PROPERTY = "code"
    const val ARGS_PROPERTY = "args"
    const val ERRORS_PROPERTY = "errors"

    const val BAD_REQUEST = "errors.common.badRequest"
    const val NOT_FOUND = "errors.common.notFound"
    const val UNEXPECTED = "errors.common.unexpected"
    const val ACCESS_DENIED = "errors.auth.accessDenied"
    const val AUTHENTICATION_REQUIRED = "errors.auth.authenticationRequired"

    private val CODES_OF_STATUSES = setOf(BAD_REQUEST, NOT_FOUND, UNEXPECTED, ACCESS_DENIED, AUTHENTICATION_REQUIRED)

    private const val DESCRIPTIONS = "https://github.com/vertyll/kotlin-api/blob/main/docs/problems.md#"
    private val CATALOG = Regex("""^(errors|validation)\.(common\.)?""")
    private val WORD_BOUNDARY = Regex("""\.|(?<=[a-z0-9])(?=[A-Z])""")

    fun of(
        status: HttpStatusCode,
        messageKey: String,
        args: Map<String, Any> = emptyMap(),
    ): ProblemDetail =
        ProblemDetail.forStatus(status).apply {
            if (messageKey !in CODES_OF_STATUSES) {
                val words = messageKey.replace(CATALOG, "").replace(WORD_BOUNDARY, " ").lowercase()
                type = URI.create(DESCRIPTIONS + words.replace(oldChar = ' ', newChar = '-'))
                title = words.replaceFirstChar { it.uppercase() }
            }
            setProperty(CODE_PROPERTY, messageKey)
            if (args.isNotEmpty()) {
                setProperty(ARGS_PROPERTY, args)
            }
        }
}
