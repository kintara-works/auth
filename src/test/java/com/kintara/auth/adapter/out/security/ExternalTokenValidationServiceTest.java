package com.kintara.auth.adapter.out.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.rest.client.reactive.QuarkusRestClientBuilder;
import org.junit.jupiter.api.*;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.CompletionStage;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.*;

@QuarkusTest
@DisplayName("External Token Validation Service Contract Tests")
class ExternalTokenValidationServiceTest {

    private WireMockServer wireMockServer;
    private ExternalTokenValidationClient tokenValidationClient;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        // Start WireMock server
        wireMockServer = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wireMockServer.start();

        // Configure REST client to use WireMock server
        tokenValidationClient = QuarkusRestClientBuilder.newBuilder()
            .baseUri(URI.create(wireMockServer.baseUrl()))
            .build(ExternalTokenValidationClient.class);

        objectMapper = new ObjectMapper();
    }

    @AfterEach
    void tearDown() {
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }

    @Nested
    @DisplayName("Token Validation Contract")
    class TokenValidationContract {

        @Test
        @DisplayName("Should validate token successfully with valid response")
        void shouldValidateTokenSuccessfullyWithValidResponse() throws Exception {
            // Arrange
            String token = "valid-jwt-token";
            Map<String, Object> validResponse = Map.of(
                "valid", true,
                "sub", "user-123",
                "email", "user@example.com",
                "exp", System.currentTimeMillis() / 1000 + 3600
            );

            wireMockServer.stubFor(post(urlEqualTo("/validate"))
                .withHeader("Content-Type", equalTo("application/json"))
                .withRequestBody(containing("\"token\":\"" + token + "\""))
                .willReturn(aResponse()
                    .withStatus(200)
                    .withHeader("Content-Type", "application/json")
                    .withBody(objectMapper.writeValueAsString(validResponse))));

            // Act
            CompletionStage<TokenValidationResponse> responseFuture =
                tokenValidationClient.validateToken(new TokenValidationRequest(token));
            TokenValidationResponse response = responseFuture.toCompletableFuture().get();

            // Assert
            assertThat(response).isNotNull();
            assertThat(response.isValid()).isTrue();
            assertThat(response.getSubject()).isEqualTo("user-123");
            assertThat(response.getEmail()).isEqualTo("user@example.com");

            // Verify the request was made correctly
            wireMockServer.verify(postRequestedFor(urlEqualTo("/validate"))
                .withHeader("Content-Type", equalTo("application/json"))
                .withRequestBody(containing("\"token\":\"" + token + "\"")));
        }

        @Test
        @DisplayName("Should handle invalid token response")
        void shouldHandleInvalidTokenResponse() throws Exception {
            // Arrange
            String invalidToken = "invalid-jwt-token";
            Map<String, Object> invalidResponse = Map.of(
                "valid", false,
                "error", "Token expired",
                "code", "TOKEN_EXPIRED"
            );

            wireMockServer.stubFor(post(urlEqualTo("/validate"))
                .withRequestBody(containing("\"token\":\"" + invalidToken + "\""))
                .willReturn(aResponse()
                    .withStatus(200)
                    .withHeader("Content-Type", "application/json")
                    .withBody(objectMapper.writeValueAsString(invalidResponse))));

            // Act
            CompletionStage<TokenValidationResponse> responseFuture =
                tokenValidationClient.validateToken(new TokenValidationRequest(invalidToken));
            TokenValidationResponse response = responseFuture.toCompletableFuture().get();

            // Assert
            assertThat(response).isNotNull();
            assertThat(response.isValid()).isFalse();
            assertThat(response.getError()).isEqualTo("Token expired");
            assertThat(response.getErrorCode()).isEqualTo("TOKEN_EXPIRED");
        }

        @Test
        @DisplayName("Should handle server error response")
        void shouldHandleServerErrorResponse() {
            // Arrange
            String token = "some-token";

            wireMockServer.stubFor(post(urlEqualTo("/validate"))
                .willReturn(aResponse()
                    .withStatus(500)
                    .withHeader("Content-Type", "application/json")
                    .withBody("{\"error\":\"Internal server error\"}")));

            // Act & Assert
            CompletionStage<TokenValidationResponse> responseFuture =
                tokenValidationClient.validateToken(new TokenValidationRequest(token));

            assertThatThrownBy(() -> responseFuture.toCompletableFuture().get())
                .hasCauseInstanceOf(jakarta.ws.rs.WebApplicationException.class);
        }

        @Test
        @DisplayName("Should handle network timeout")
        void shouldHandleNetworkTimeout() {
            // Arrange
            String token = "timeout-token";

            wireMockServer.stubFor(post(urlEqualTo("/validate"))
                .willReturn(aResponse()
                    .withStatus(200)
                    .withFixedDelay(5000) // 5-second delay
                    .withBody("{\"valid\":true}")));

            // Act & Assert
            CompletionStage<TokenValidationResponse> responseFuture =
                tokenValidationClient.validateToken(new TokenValidationRequest(token));

            // Should time out before 5 seconds (assuming client timeout < 5s)
            assertThatThrownBy(() -> responseFuture.toCompletableFuture().get(
                java.time.Duration.ofSeconds(2).toMillis(),
                java.util.concurrent.TimeUnit.MILLISECONDS))
                .isInstanceOf(java.util.concurrent.TimeoutException.class);
        }
    }

    @Nested
    @DisplayName("Request Validation Contract")
    class RequestValidationContract {

        @Test
        @DisplayName("Should send correct request format")
        void shouldSendCorrectRequestFormat() throws Exception {
            // Arrange
            String token = "test-token-123";

            wireMockServer.stubFor(post(urlEqualTo("/validate"))
                .willReturn(aResponse()
                    .withStatus(200)
                    .withHeader("Content-Type", "application/json")
                    .withBody("{\"valid\":true,\"sub\":\"user-123\"}")));

            // Act
            tokenValidationClient.validateToken(new TokenValidationRequest(token))
                .toCompletableFuture().get();

            // Assert - Verify request structure
            wireMockServer.verify(postRequestedFor(urlEqualTo("/validate"))
                .withHeader("Content-Type", equalTo("application/json"))
                .withHeader("User-Agent", matching(".*"))
                .withRequestBody(matchingJsonPath("$.token", equalTo(token))));
        }

        @Test
        @DisplayName("Should include required headers")
        void shouldIncludeRequiredHeaders() throws Exception {
            // Arrange
            wireMockServer.stubFor(post(urlEqualTo("/validate"))
                .willReturn(aResponse()
                    .withStatus(200)
                    .withBody("{\"valid\":true}")));

            // Act
            tokenValidationClient.validateToken(new TokenValidationRequest("test-token"))
                .toCompletableFuture().get();

            // Assert
            wireMockServer.verify(postRequestedFor(urlEqualTo("/validate"))
                .withHeader("Content-Type", equalTo("application/json"))
                .withHeader("Accept", equalTo("application/json")));
        }
    }

    @Nested
    @DisplayName("Response Format Contract")
    class ResponseFormatContract {

        @Test
        @DisplayName("Should handle minimal valid response")
        void shouldHandleMinimalValidResponse() throws Exception {
            // Arrange
            Map<String, Object> minimalResponse = Map.of("valid", true);

            wireMockServer.stubFor(post(urlEqualTo("/validate"))
                .willReturn(aResponse()
                    .withStatus(200)
                    .withHeader("Content-Type", "application/json")
                    .withBody(objectMapper.writeValueAsString(minimalResponse))));

            // Act
            CompletionStage<TokenValidationResponse> responseFuture =
                tokenValidationClient.validateToken(new TokenValidationRequest("token"));
            TokenValidationResponse response = responseFuture.toCompletableFuture().get();

            // Assert
            assertThat(response).isNotNull();
            assertThat(response.isValid()).isTrue();
        }

        @Test
        @DisplayName("Should handle response with extra fields")
        void shouldHandleResponseWithExtraFields() throws Exception {
            // Arrange
            Map<String, Object> extendedResponse = Map.of(
                "valid", true,
                "sub", "user-123",
                "email", "user@example.com",
                "roles", java.util.List.of("USER", "ADMIN"),
                "metadata", Map.of("lastLogin", "2023-12-01T10:00:00Z"),
                "unknownField", "should-be-ignored"
            );

            wireMockServer.stubFor(post(urlEqualTo("/validate"))
                .willReturn(aResponse()
                    .withStatus(200)
                    .withHeader("Content-Type", "application/json")
                    .withBody(objectMapper.writeValueAsString(extendedResponse))));

            // Act
            CompletionStage<TokenValidationResponse> responseFuture =
                tokenValidationClient.validateToken(new TokenValidationRequest("token"));
            TokenValidationResponse response = responseFuture.toCompletableFuture().get();

            // Assert
            assertThat(response).isNotNull();
            assertThat(response.isValid()).isTrue();
            assertThat(response.getSubject()).isEqualTo("user-123");
            assertThat(response.getEmail()).isEqualTo("user@example.com");
            // Extra fields should not break deserialization
        }

        @Test
        @DisplayName("Should handle malformed JSON response")
        void shouldHandleMalformedJsonResponse() {
            // Arrange
            wireMockServer.stubFor(post(urlEqualTo("/validate"))
                .willReturn(aResponse()
                    .withStatus(200)
                    .withHeader("Content-Type", "application/json")
                    .withBody("{ invalid json }")));

            // Act & Assert
            CompletionStage<TokenValidationResponse> responseFuture =
                tokenValidationClient.validateToken(new TokenValidationRequest("token"));

            assertThatThrownBy(() -> responseFuture.toCompletableFuture().get())
                .hasCauseInstanceOf(jakarta.ws.rs.ProcessingException.class);
        }
    }

    // DTOs for the contract test
    public static class TokenValidationRequest {
        private final String token;

        public TokenValidationRequest(String token) {
            this.token = token;
        }

        public String getToken() {
            return token;
        }
    }

    public static class TokenValidationResponse {
        private boolean valid;
        private String subject;
        private String email;
        private String error;
        private String errorCode;

        // Constructors, getters, setters
        public TokenValidationResponse() {}

        public boolean isValid() { return valid; }
        public void setValid(boolean valid) { this.valid = valid; }

        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getError() { return error; }
        public void setError(String error) { this.error = error; }

        public String getErrorCode() { return errorCode; }
        public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    }

    // Mock REST client interface
    @jakarta.ws.rs.Path("/")
    public interface ExternalTokenValidationClient {
        @jakarta.ws.rs.POST
        @jakarta.ws.rs.Path("/validate")
        @jakarta.ws.rs.Consumes("application/json")
        @jakarta.ws.rs.Produces("application/json")
        CompletionStage<TokenValidationResponse> validateToken(TokenValidationRequest request);
    }
}