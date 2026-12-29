package com.vertyll.kotlinapi.config

import com.vertyll.kotlinapi.role.enums.RoleType
import io.swagger.v3.core.converter.ModelConverter
import io.swagger.v3.core.jackson.ModelResolver
import io.swagger.v3.oas.annotations.OpenAPIDefinition
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType
import io.swagger.v3.oas.annotations.extensions.Extension
import io.swagger.v3.oas.annotations.extensions.ExtensionProperty
import io.swagger.v3.oas.annotations.info.Contact
import io.swagger.v3.oas.annotations.info.Info
import io.swagger.v3.oas.annotations.security.SecurityScheme
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tools.jackson.databind.PropertyNamingStrategies
import tools.jackson.databind.json.JsonMapper

/**
 * What the description of the API says of the API itself. Its `x-api-id` is never changed, and never copied to another
 * API; its version is raised with every change of the API.
 */
@Configuration
@OpenAPIDefinition(
    info =
        Info(
            title = "Kotlin API",
            version = "2.1.0",
            description = "The users, their roles and the translations",
            contact = Contact(name = "Vertyll", url = "https://github.com/vertyll/kotlin-api"),
            extensions = [
                Extension(
                    properties = [
                        ExtensionProperty(name = "x-api-id", value = "f0c0eb1c-99b5-4cb0-a587-3fcf6cdbd989"),
                        ExtensionProperty(name = "x-audience", value = "component-internal"),
                    ],
                ),
            ],
        ),
)
@SecurityScheme(
    name = OperationDescriptions.BEARER,
    description = "An access token of Keycloak; the browser is signed in by its session cookie instead",
    scheme = "bearer",
    type = SecuritySchemeType.HTTP,
    bearerFormat = "JWT",
    `in` = SecuritySchemeIn.HEADER,
)
class OpenApiConfig {
    /** Names the fields in the description as the API writes them; springdoc reads the models with a mapper of its own. */
    @Bean
    @ConditionalOnProperty("springdoc.api-docs.enabled")
    fun modelResolver(): ModelResolver =
        ModelResolver(
            JsonMapper
                .builder()
                .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .build(),
        )

    /** The values of these may grow without the API being broken; a client has a default for one it does not know. */
    @Bean
    @ConditionalOnProperty("springdoc.api-docs.enabled")
    fun openEnumerations(): ModelConverter = OpenEnumerations(RoleType::class)

    @Bean
    @ConditionalOnProperty("springdoc.api-docs.enabled")
    internal fun operationDescriptions() = OperationDescriptions()
}
