package com.vertyll.kotlinapi.config

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.MDC
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.util.UUID

/**
 * Has a request handled under its flow id, taken from the `X-Flow-ID` header or made here: every line logged for the
 * request has it, and the response returns it, so whoever reports a fault can say which request it was. It runs before
 * every other filter, so that what they log and refuse has the id too.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class FlowIdFilter : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        chain: FilterChain,
    ) {
        val flowId = response.getHeader(HEADER) ?: flowIdOf(request.getHeader(HEADER))
        response.setHeader(HEADER, flowId)
        MDC.putCloseable(LOG_KEY, flowId).use { chain.doFilter(request, response) }
    }

    /** The error page the container forwards to is written under the id the request had. */
    override fun shouldNotFilterErrorDispatch(): Boolean = false

    /** So is what an asynchronous request does after its thread was given back. */
    override fun shouldNotFilterAsyncDispatch(): Boolean = false

    private fun flowIdOf(received: String?): String = received?.takeIf(SAFE_TO_LOG::matches) ?: UUID.randomUUID().toString()

    companion object {
        const val HEADER = "X-Flow-ID"

        /** The key of the logging context the id stands under, which `logging.pattern.correlation` prints. */
        const val LOG_KEY = "flow_id"

        private val SAFE_TO_LOG = Regex("[a-zA-Z0-9/+_=-]{1,128}")
    }
}
