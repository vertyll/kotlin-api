package com.vertyll.kotlinapi

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.assertj.MockMvcTester

@SpringBootTest(properties = ["springdoc.api-docs.enabled=true"])
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration::class)
class KotlinApiApplicationTests(
    @Autowired private val mvc: MockMvcTester,
) {
    @Test
    fun `the description of the API names the paths and fields as the API does`() {
        assertThat(mvc.get().uri("/v3/api-docs"))
            .hasStatusOk()
            .bodyText()
            .contains("\"x-api-id\"", "\"x-audience\"", "Extensible enum.")
            .contains("\"/users/me\"", "\"/admin/translations/imports\"", "\"default_text\"", "\"updated_at\"")
            .doesNotContain("\"/api/", "\"defaultText\"", "\"updatedAt\"")
    }

    @Test
    fun `a translation is written in snake case`() {
        assertThat(mvc.get().uri("/admin/translations").with(administrator()))
            .hasStatusOk()
            .bodyText()
            .contains("\"default_text\"", "\"updated_at\"")
    }

    @Test
    fun `a path whose identifier is no identifier leads nowhere`() {
        assertThat(mvc.get().uri("/users/first").with(administrator())).hasStatus(HttpStatus.NOT_FOUND)
        assertThat(mvc.get().uri("/admin/translations?status=unknown").with(administrator()))
            .hasStatus(HttpStatus.BAD_REQUEST)
    }

    private fun administrator() = jwt().authorities(SimpleGrantedAuthority("ROLE_ADMIN"))
}
