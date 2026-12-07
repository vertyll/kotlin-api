package com.vertyll.kotlinapi

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.testcontainers.containers.GenericContainer
import org.testcontainers.postgresql.PostgreSQLContainer
import java.time.Duration

@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {
    @Bean
    @ServiceConnection
    fun postgresContainer(): PostgreSQLContainer =
        PostgreSQLContainer(POSTGRES_IMAGE).withStartupTimeout(Duration.ofMinutes(2)).withStartupAttempts(3)

    @Bean
    @ServiceConnection(name = "redis")
    fun redisContainer(): GenericContainer<*> =
        GenericContainer(REDIS_IMAGE).withStartupTimeout(Duration.ofMinutes(2)).withStartupAttempts(3).withExposedPorts(REDIS_PORT)

    companion object {
        // Kept equal to docker-compose.local.yml.
        internal const val POSTGRES_IMAGE = "postgres:18.7-alpine"
        internal const val REDIS_IMAGE = "redis:8.12.1-alpine"
        private const val REDIS_PORT = 6379
    }
}
