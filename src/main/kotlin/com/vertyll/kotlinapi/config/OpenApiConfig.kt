package com.vertyll.kotlinapi.config

import io.swagger.v3.core.jackson.ModelResolver
import io.swagger.v3.oas.annotations.OpenAPIDefinition
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType
import io.swagger.v3.oas.annotations.info.Info
import io.swagger.v3.oas.annotations.security.SecurityScheme
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tools.jackson.databind.PropertyNamingStrategies
import tools.jackson.databind.json.JsonMapper

@Configuration
@OpenAPIDefinition(
    info =
        Info(
            title = "Kotlin API",
            version = "2.0.0",
            description = "Kotlin API documentation",
        ),
)
@SecurityScheme(
    name = "bearerAuth",
    description = "JWT auth description",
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
}
