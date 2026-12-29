package com.vertyll.kotlinapi.config

import jakarta.servlet.DispatcherType
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatIllegalStateException
import org.junit.jupiter.api.Test
import org.slf4j.MDC
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse

class FlowIdFilterTest {
    private val filter = FlowIdFilter()
    private val request = MockHttpServletRequest()
    private val response = MockHttpServletResponse()

    private fun loggedId(): String? {
        var logged: String? = null
        filter.doFilter(request, response) { _, _ -> logged = MDC.get(FlowIdFilter.LOG_KEY) }
        return logged
    }

    @Test
    fun `logs and returns the id it was given`() {
        request.addHeader(FlowIdFilter.HEADER, "GKY7oDhpSiKY_gAAAABZ_A")

        assertThat(loggedId()).isEqualTo("GKY7oDhpSiKY_gAAAABZ_A")
        assertThat(response.getHeader(FlowIdFilter.HEADER)).isEqualTo("GKY7oDhpSiKY_gAAAABZ_A")
        assertThat(MDC.get(FlowIdFilter.LOG_KEY)).isNull()
    }

    @Test
    fun `makes an id where there is none`() {
        assertThat(loggedId()).isNotBlank().isEqualTo(response.getHeader(FlowIdFilter.HEADER))
    }

    @Test
    fun `replaces an id it cannot take`() {
        for (received in listOf("", "a b", "a\nINFO forged", "x".repeat(129))) {
            val answer = MockHttpServletResponse()
            filter.doFilter(MockHttpServletRequest().apply { addHeader(FlowIdFilter.HEADER, received) }, answer) { _, _ -> }

            assertThat(answer.getHeader(FlowIdFilter.HEADER)).isNotBlank().isNotEqualTo(received)
        }
    }

    @Test
    fun `writes an error page under the id the request had`() {
        val first = loggedId()

        request.dispatcherType = DispatcherType.ERROR

        assertThat(loggedId()).isEqualTo(first)
    }

    @Test
    fun `returns the id of a request that failed`() {
        assertThatIllegalStateException().isThrownBy { filter.doFilter(request, response) { _, _ -> error("failed") } }

        assertThat(response.getHeader(FlowIdFilter.HEADER)).isNotBlank()
        assertThat(MDC.get(FlowIdFilter.LOG_KEY)).isNull()
    }
}
