package com.vertyll.kotlinapi

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.assertj.MockMvcTester
import java.nio.file.Path
import kotlin.io.path.createParentDirectories
import kotlin.io.path.writeText

@SpringBootTest(properties = ["springdoc.api-docs.enabled=true"])
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration::class)
class KotlinApiApplicationTests(
    @Autowired private val mvc: MockMvcTester,
) {
    @Test
    fun `the description of the API is written out for the linter`() {
        assertThat(mvc.get().uri("/v3/api-docs"))
            .hasStatusOk()
            .bodyText()
            .satisfies({ DESCRIPTION.createParentDirectories().writeText(it) })

        assertThat(DESCRIPTION).isNotEmptyFile()
    }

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
    fun `the description says what an endpoint asks for and how it refuses`() {
        val description = assertThat(mvc.get().uri("/v3/api-docs")).hasStatusOk().bodyJson()

        description.extractingPath("$.paths['/users/{id}'].get.security[0].bearerAuth[0]").isEqualTo("ADMIN")
        description.extractingPath("$.paths['/users/me'].get.security[0].bearerAuth[0]").isEqualTo("uid")
        description.extractingPath("$.paths['/translations/{language}'].get.security").asArray().isEmpty()
        description.extractingPath("$.paths['/translations/{language}'].get.responses['200'].headers.ETag").isNotNull()
        description
            .extractingPath("$.paths['/translations/{language}'].get.parameters[0].schema.format")
            .isEqualTo("bcp47")
        description
            .extractingPath("$.paths['/users/me'].get.responses.default.content['application/problem+json'].schema['\$ref']")
            .isEqualTo("#/components/schemas/Problem")
    }

    @Test
    fun `the description names the answer of every endpoint beside its refusals`() {
        assertThat(mvc.get().uri("/v3/api-docs"))
            .bodyJson()
            .extractingPath("$.paths[*][*].responses")
            .asArray()
            .isNotEmpty()
            .allSatisfy({ responses ->
                assertThat((responses as Map<*, *>).keys).anySatisfy({ assertThat(it).asString().startsWith("2") })
            })
    }

    @Test
    fun `a field the API does not know is refused`() {
        assertThat(
            mvc
                .put()
                .uri("/admin/translations/common.save/en")
                .with(administrator())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"text": "Keep", "tekst": "Keep"}"""),
        ).hasStatus(HttpStatus.BAD_REQUEST)
            .bodyJson()
            .extractingPath("$.code")
            .isEqualTo("errors.common.badRequest")
    }

    @Test
    fun `a required field left out or null is named`() {
        listOf("{}", """{"text": null}""").forEach { body ->
            assertThat(
                mvc
                    .put()
                    .uri("/admin/translations/common.save/en")
                    .with(administrator())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body),
            ).hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.errors.text")
                .asArray()
                .hasSize(1)
        }
    }

    @Test
    fun `the spaces around a text are not kept`() {
        assertThat(
            mvc
                .put()
                .uri("/admin/translations/errors.common.validationFailed/en")
                .with(administrator())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"text": " Keep "}"""),
        ).hasStatusOk()
            .bodyJson()
            .extractingPath("$.translations[?(@.language == 'en')].text")
            .asArray()
            .containsExactly("Keep")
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

    private companion object {
        private val DESCRIPTION: Path = Path.of("build", "openapi", "openapi.json")
    }
}
