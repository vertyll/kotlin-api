package com.vertyll.kotlinapi.config

import com.vertyll.kotlinapi.TestcontainersConfiguration
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.test.context.ActiveProfiles
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

/** The catalogue as the embedded server sends it, which compresses no answer whose `ETag` is strong. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration::class)
class CompressionTest {
    @LocalServerPort
    private var port: Int = 0

    @Test
    fun `the catalogue is compressed, and not sent again while it stays the same`() {
        val first = catalogue()
        val etag = first.headers().firstValue(HttpHeaders.ETAG).orElseThrow()

        assertThat(first.headers().allValues(HttpHeaders.CONTENT_ENCODING)).containsExactly("gzip")
        assertThat(catalogue(HttpHeaders.IF_NONE_MATCH, etag).statusCode()).isEqualTo(HttpStatus.NOT_MODIFIED.value())
    }

    private fun catalogue(vararg headers: String): HttpResponse<Void> =
        HttpClient.newHttpClient().use { http ->
            http.send(
                HttpRequest
                    .newBuilder(URI.create("http://localhost:$port/translations/en"))
                    .headers(HttpHeaders.ACCEPT_ENCODING, "gzip", *headers)
                    .build(),
                HttpResponse.BodyHandlers.discarding(),
            )
        }
}
