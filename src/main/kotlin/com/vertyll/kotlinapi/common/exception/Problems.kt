package com.vertyll.kotlinapi.common.exception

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

    private const val DESCRIPTIONS = "https://github.com/vertyll/kotlin-api/blob/main/docs/problems.md#"
    private val CATALOG = Regex("""^(errors|validation)\.(common\.)?""")
    private val WORD_BOUNDARY = Regex("""\.|(?<=[a-z0-9])(?=[A-Z])""")

    fun of(
        errorCode: ErrorCode,
        args: Map<String, Any> = emptyMap(),
    ): ProblemDetail =
        ProblemDetail.forStatus(errorCode.status).apply {
            if (!errorCode.ofStatus) {
                title = titleOf(errorCode)
                type = URI.create(DESCRIPTIONS + titleOf(errorCode).lowercase().replace(oldChar = ' ', newChar = '-'))
            }
            setProperty(CODE_PROPERTY, errorCode.key)
            if (args.isNotEmpty()) {
                setProperty(ARGS_PROPERTY, args)
            }
        }

    /** `Translation empty message` of `errors.translation.emptyMessage`. */
    fun titleOf(errorCode: ErrorCode): String =
        errorCode.key
            .replace(CATALOG, "")
            .replace(WORD_BOUNDARY, " ")
            .lowercase()
            .replaceFirstChar { it.uppercase() }
}
