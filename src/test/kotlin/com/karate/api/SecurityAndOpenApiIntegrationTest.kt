package com.karate.api

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.context.WebApplicationContext
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.util.UUID
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@Testcontainers
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.MOCK,
    properties = [
        "APP_NAME=karate-master-duel-api-test",
        "SECURITY_USER_NAME=admin",
        "SECURITY_USER_PASSWORD=admin123",
        "SERVER_PORT=0",
        "JWT_SECRET=test-secret-key-with-at-least-thirty-two-bytes-1234567890",
        "JWT_EXPIRATION=86400000"
    ]
)
class SecurityAndOpenApiIntegrationTest {

    @Autowired
    private lateinit var webApplicationContext: WebApplicationContext

    private lateinit var mockMvc: MockMvc
    private val objectMapper = ObjectMapper()

    @BeforeEach
    fun setUp() {
        val builder = MockMvcBuilders.webAppContextSetup(webApplicationContext)
        builder.apply<DefaultMockMvcBuilder>(springSecurity())
        mockMvc = builder.build()
    }

    @Test
    fun `protected endpoints require a valid bearer token`() {
        mockMvc.perform(get("/api/v1/games/available"))
            .andExpect(status().isUnauthorized)
        mockMvc.perform(get("/api/v1/cards"))
            .andExpect(status().isUnauthorized)
        mockMvc.perform(get("/api/v1/players"))
            .andExpect(status().isUnauthorized)
        mockMvc.perform(get("/api/v1/games/available").header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `register returns a JWT that grants access to protected endpoints`() {
        val suffix = UUID.randomUUID().toString()
        val response = mockMvc.perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "username": "user-$suffix",
                      "email": "user-$suffix@example.com",
                      "password": "secret123"
                    }
                    """.trimIndent()
                )
        )
            .andExpect(status().isOk)
            .andReturn()
            .response
            .contentAsString

        val token = objectMapper.readTree(response).get("token").asText()
        assertTrue(token.isNotBlank())

        mockMvc.perform(
            get("/api/v1/games/available")
                .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
        ).andExpect(status().isOk)

        mockMvc.perform(
            get("/api/v1/players")
                .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
        ).andExpect(status().isOk)
    }

    @Test
    fun `public endpoints remain accessible without a token`() {
        mockMvc.perform(get("/api/v1/health"))
            .andExpect(status().isOk)
        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk)
    }

    @Test
    fun `openapi document exposes bearer auth and does not hardcode localhost`() {
        val response = mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk)
            .andReturn()
            .response
            .contentAsString

        assertTrue(response.contains("bearerAuth"))
        assertFalse(response.contains("http://localhost:8080"))
        assertTrue(response.contains("\"url\":\"/\""))
    }

    companion object {
        @Container
        @JvmStatic
        val postgres: PostgreSQLContainer<Nothing> = PostgreSQLContainer("postgres:16-alpine")

        @JvmStatic
        @DynamicPropertySource
        fun registerDatasourceProperties(registry: DynamicPropertyRegistry) {
            registry.add("DB_URL") { postgres.jdbcUrl }
            registry.add("DB_USER") { postgres.username }
            registry.add("DB_PASSWORD") { postgres.password }
        }
    }
}
