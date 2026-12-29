package com.vertyll.kotlinapi.translation.controller

import com.vertyll.kotlinapi.translation.dto.CatalogueResponseDto
import com.vertyll.kotlinapi.translation.service.TranslationService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.headers.Header
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.security.SecurityRequirements
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.CacheControl
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import tools.jackson.databind.ObjectMapper
import java.security.MessageDigest

@RestController
@SecurityRequirements
@RequestMapping("/translations")
@Tag(name = "Translations", description = "ICU MessageFormat catalogue for clients")
class TranslationController(
    private val translationService: TranslationService,
    private val objectMapper: ObjectMapper,
) {
    /** A client asks each time whether the messages have changed, so that a changed one is not shown as it was. */
    @GetMapping("/{language}")
    @Operation(summary = "Get every message of one language, keyed by message key")
    @ApiResponse(
        responseCode = "200",
        description = "The texts of the language.",
        useReturnTypeSchema = true,
        headers = [
            Header(name = HttpHeaders.ETAG, description = "Changes with the texts.", schema = Schema(type = "string")),
            Header(
                name = HttpHeaders.CACHE_CONTROL,
                description = "Always no-cache: ask each time, with If-None-Match.",
                schema = Schema(type = "string"),
            ),
        ],
    )
    @ApiResponse(responseCode = "304", description = "The texts are as the client has them.", content = [Content()])
    fun messages(
        @PathVariable language: String,
    ): ResponseEntity<CatalogueResponseDto> {
        val messages = translationService.messages(language)
        return ResponseEntity
            .ok()
            .cacheControl(CacheControl.noCache())
            .eTag("W/\"${fingerprintOf(messages)}\"")
            .body(CatalogueResponseDto(language, messages))
    }

    private fun fingerprintOf(messages: Map<String, String>): String =
        MessageDigest.getInstance("SHA-256").digest(objectMapper.writeValueAsBytes(messages)).toHexString()
}
