package com.karate.api.config

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Contact
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.info.License
import io.swagger.v3.oas.models.security.SecurityScheme
import io.swagger.v3.oas.models.servers.Server
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfig {

    @Value("\${spring.application.name}")
    private lateinit var appName: String

    @Value("\${OPENAPI_SERVER_URL:}")
    private var serverUrl: String = ""

    @Bean
    fun openAPI(): OpenAPI {
        val api = OpenAPI()
            .info(
                Info()
                    .title("Karate Cards Master API")
                    .description("API para el juego de cartas táctico basado en el Karate Shotokan")
                    .version("1.0.0")
                    .contact(
                        Contact()
                            .name("Karate Cards Team")
                            .email("contact@karatecards.com")
                    )
                    .license(
                        License()
                            .name("Apache 2.0")
                            .url("https://www.apache.org/licenses/LICENSE-2.0")
                    )
            )
            .components(
                Components().addSecuritySchemes(
                    "bearerAuth",
                    SecurityScheme()
                        .name("bearerAuth")
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                )
            )

        val servers = if (serverUrl.isNotBlank()) {
            listOf(Server().url(serverUrl).description("Configured server"))
        } else {
            listOf(Server().url("/").description("Current server"))
        }
        api.servers(servers)

        return api
    }
}
