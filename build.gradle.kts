plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.spring)
    alias(libs.plugins.kotlin.jpa)
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.sonarqube)
    jacoco
}

group = "com.vertyll"
version = "0.0.1-SNAPSHOT"
description = "Showcase Kotlin and Spring Boot API"

extra["author"] = "Mikołaj Gawron"
extra["email"] = "gawrmiko@gmail.com"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(libs.versions.java.get())
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.kotlin.reflect)
    implementation(libs.jackson.module.kotlin)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.spring.boot.starter.mail)
    implementation(libs.spring.boot.starter.security)
    implementation(libs.spring.boot.starter.security.oauth2.client)
    implementation(libs.spring.boot.starter.security.oauth2.resource.server)
    implementation(libs.spring.boot.starter.session.data.redis)
    if (System.getProperty("os.name").startsWith("Mac")) {
        val arch = if (System.getProperty("os.arch") == "aarch64") "osx-aarch_64" else "osx-x86_64"
        runtimeOnly(variantOf(libs.netty.resolver.dns.native.macos) { classifier(arch) })
    }
    implementation(libs.spring.boot.starter.validation)
    implementation(libs.spring.boot.starter.webmvc)
    implementation(libs.spring.boot.starter.restclient)
    implementation(libs.springdoc.openapi.starter.webmvc.ui)
    implementation(libs.icu4j)
    implementation(libs.spring.boot.starter.flyway) {
        exclude(group = "org.flywaydb", module = "flyway-core")
    }
    implementation(libs.bundles.flyway)

    runtimeOnly(libs.postgresql)
    developmentOnly(libs.spring.boot.devtools)

    testImplementation(libs.bundles.test.starters)
    testImplementation(libs.bundles.testcontainers)
    testImplementation(libs.mockito.core)
    testImplementation(libs.mockito.junit.jupiter)
    testImplementation(libs.mockito.kotlin)
    testImplementation(libs.kotlin.test.junit5)
    testRuntimeOnly(libs.junit.platform.launcher)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xjsr305=strict",
        )
    }
}

allOpen {
    annotation("jakarta.persistence.Entity")
    annotation("jakarta.persistence.MappedSuperclass")
    annotation("jakarta.persistence.Embeddable")
}

detekt {
    toolVersion = libs.versions.detekt.get()
    config.setFrom(files("$projectDir/config/detekt/detekt.yml"))
    buildUponDefaultConfig = true
    allRules = true
}

tasks.named("detekt") {
    dependsOn("detektMain", "detektTest")
}

// ktlint and detekt run on the Kotlin compiler they declare, which the Spring Boot BOM would raise to the project's Kotlin.
configurations.matching { it.name.startsWith("ktlint") || it.name == "detekt" }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin") {
            requested.version?.let(::useVersion)
        }
    }
}

ktlint {
    version.set(
        libs.versions.ktlint.engine
            .get(),
    )
    verbose.set(true)
    outputToConsole.set(true)
    coloredOutput.set(true)
    reporters {
        reporter(org.jlleitschuh.gradle.ktlint.reporter.ReporterType.CHECKSTYLE)
        reporter(org.jlleitschuh.gradle.ktlint.reporter.ReporterType.HTML)
    }
    filter {
        exclude("**/generated/**")
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
    jvmArgumentProviders.add(
        CommandLineArgumentProvider {
            classpath.filter { it.name.startsWith("mockito-core") }.files.map { "-javaagent:${it.absolutePath}" } +
                "-Xshare:off"
        },
    )

    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1)
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required = true
    }
}

tasks.named("sonar") {
    dependsOn(tasks.jacocoTestReport)
}

sonar {
    properties {
        property("sonar.projectKey", "kotlin-api")
        property("sonar.projectName", "kotlin-api")
        property("sonar.issue.ignore.multicriteria", "localSecrets,uploadLimitsYaml")
        property("sonar.issue.ignore.multicriteria.localSecrets.ruleKey", "java:S6437")
        property("sonar.issue.ignore.multicriteria.localSecrets.resourceKey", "**/application-local.*")
        property("sonar.issue.ignore.multicriteria.uploadLimitsYaml.ruleKey", "java:S5693")
        property("sonar.issue.ignore.multicriteria.uploadLimitsYaml.resourceKey", "**/application*.yml")
    }
}

tasks.bootJar {
    archiveFileName.set("kotlin-api.jar")
}
