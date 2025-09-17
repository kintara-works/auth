package com.kintara.auth.e2e;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.*;
import org.testcontainers.containers.CassandraContainer;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@TestProfile(E2ETestProfile.class)
@Testcontainers
@DisplayName("Authentication Service E2E Smoke Tests")
class AuthenticationSmokeTest {

    @Container
    static final CassandraContainer<?> cassandraContainer = new CassandraContainer<>("cassandra:4.1")
            .withExposedPorts(9042)
            .withStartupTimeout(java.time.Duration.ofMinutes(3));

    @Container
    static final KafkaContainer kafkaContainer = new KafkaContainer(
            DockerImageName.parse("confluentinc/cp-kafka:7.4.0"))
            .withStartupTimeout(java.time.Duration.ofMinutes(2));

    @BeforeAll
    static void setUp() {
        // Wait for containers to be ready
        cassandraContainer.start();
        kafkaContainer.start();

        // Configure RestAssured
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    @Nested
    @DisplayName("Health Check Tests")
    class HealthCheckTests {

        @Test
        @DisplayName("Application should be healthy")
        void applicationShouldBeHealthy() {
            given()
                .when()
                .get("/q/health/ready")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"))
                .body("checks", hasSize(greaterThanOrEqualTo(1)));
        }

        @Test
        @DisplayName("Liveness check should pass")
        void livenessCheckShouldPass() {
            given()
                .when()
                .get("/q/health/live")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"));
        }

        @Test
        @DisplayName("Metrics endpoint should be accessible")
        void metricsEndpointShouldBeAccessible() {
            given()
                .when()
                .get("/q/metrics")
                .then()
                .statusCode(200)
                .contentType(ContentType.TEXT);
        }
    }

    @Nested
    @DisplayName("GraphQL Endpoint Tests")
    class GraphQLEndpointTests {

        @Test
        @DisplayName("GraphQL endpoint should be accessible")
        void graphQLEndpointShouldBeAccessible() {
            String introspectionQuery = """
                {
                  __schema {
                    types {
                      name
                    }
                  }
                }
                """;

            given()
                .contentType(ContentType.JSON)
                .body(Map.of("query", introspectionQuery))
                .when()
                .post("/graphql")
                .then()
                .statusCode(200)
                .body("data", notNullValue())
                .body("data.__schema", notNullValue())
                .body("data.__schema.types", hasSize(greaterThan(0)));
        }

        @Test
        @DisplayName("GraphQL schema should include authentication types")
        void graphQLSchemaShouldIncludeAuthenticationTypes() {
            String typeQuery = """
                {
                  __type(name: "AuthPayload") {
                    name
                    fields {
                      name
                      type {
                        name
                      }
                    }
                  }
                }
                """;

            given()
                .contentType(ContentType.JSON)
                .body(Map.of("query", typeQuery))
                .when()
                .post("/graphql")
                .then()
                .statusCode(200)
                .body("data.__type", notNullValue())
                .body("data.__type.name", equalTo("AuthPayload"));
        }
    }

    @Nested
    @DisplayName("Authentication Flow Tests")
    class AuthenticationFlowTests {

        @Test
        @DisplayName("Should handle authentication mutation gracefully")
        void shouldHandleAuthenticationMutationGracefully() {
            String authMutation = """
                mutation {
                  authenticate(input: {
                    email: "nonexistent@example.com",
                    password: "testpassword"
                  }) {
                    success
                    errorMessage
                  }
                }
                """;

            given()
                .contentType(ContentType.JSON)
                .body(Map.of("query", authMutation))
                .when()
                .post("/graphql")
                .then()
                .statusCode(200)
                .body("data.authenticate", notNullValue())
                .body("data.authenticate.success", equalTo(false))
                .body("data.authenticate.errorMessage", notNullValue());
        }

        @Test
        @DisplayName("Should validate token mutation structure")
        void shouldValidateTokenMutationStructure() {
            String validateMutation = """
                mutation {
                  validateToken(input: {
                    token: "invalid-token"
                  }) {
                    valid
                    errorMessage
                  }
                }
                """;

            given()
                .contentType(ContentType.JSON)
                .body(Map.of("query", validateMutation))
                .when()
                .post("/graphql")
                .then()
                .statusCode(200)
                .body("data.validateToken", notNullValue())
                .body("data.validateToken.valid", equalTo(false));
        }
    }

    @Nested
    @DisplayName("API Documentation Tests")
    class ApiDocumentationTests {

        @Test
        @DisplayName("OpenAPI documentation should be available")
        void openApiDocumentationShouldBeAvailable() {
            given()
                .when()
                .get("/q/openapi")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("openapi", notNullValue())
                .body("info.title", containsString("auth"));
        }

        @Test
        @DisplayName("Swagger UI should be accessible")
        void swaggerUiShouldBeAccessible() {
            given()
                .when()
                .get("/q/swagger-ui")
                .then()
                .statusCode(200)
                .contentType(ContentType.HTML);
        }

        @Test
        @DisplayName("GraphQL UI should be accessible")
        void graphQLUiShouldBeAccessible() {
            given()
                .when()
                .get("/q/graphql-ui")
                .then()
                .statusCode(200)
                .contentType(ContentType.HTML);
        }
    }

    @Nested
    @DisplayName("Error Handling Tests")
    class ErrorHandlingTests {

        @Test
        @DisplayName("Should handle malformed GraphQL queries")
        void shouldHandleMalformedGraphQLQueries() {
            String malformedQuery = "{ invalid graphql syntax }";

            given()
                .contentType(ContentType.JSON)
                .body(Map.of("query", malformedQuery))
                .when()
                .post("/graphql")
                .then()
                .statusCode(200)
                .body("errors", hasSize(greaterThan(0)));
        }

        @Test
        @DisplayName("Should handle missing request body")
        void shouldHandleMissingRequestBody() {
            given()
                .contentType(ContentType.JSON)
                .when()
                .post("/graphql")
                .then()
                .statusCode(400);
        }

        @Test
        @DisplayName("Should handle unsupported HTTP methods")
        void shouldHandleUnsupportedHttpMethods() {
            given()
                .when()
                .put("/graphql")
                .then()
                .statusCode(405);
        }
    }

    @Nested
    @DisplayName("Security Headers Tests")
    class SecurityHeadersTests {

        @Test
        @DisplayName("Should include security headers in responses")
        void shouldIncludeSecurityHeadersInResponses() {
            given()
                .when()
                .get("/q/health/ready")
                .then()
                .statusCode(200)
                .header("X-Content-Type-Options", notNullValue())
                .header("X-Frame-Options", notNullValue());
        }
    }

    @Nested
    @DisplayName("Performance Smoke Tests")
    class PerformanceSmokeTests {

        @Test
        @DisplayName("Health check should respond quickly")
        void healthCheckShouldRespondQuickly() {
            given()
                .when()
                .get("/q/health/ready")
                .then()
                .statusCode(200)
                .time(lessThan(1000L)); // Should respond within 1 second
        }

        @Test
        @DisplayName("GraphQL introspection should respond within reasonable time")
        void graphQLIntrospectionShouldRespondWithinReasonableTime() {
            String simpleQuery = "{ __schema { queryType { name } } }";

            given()
                .contentType(ContentType.JSON)
                .body(Map.of("query", simpleQuery))
                .when()
                .post("/graphql")
                .then()
                .statusCode(200)
                .time(lessThan(2000L)); // Should respond within 2 seconds
        }
    }

    @Nested
    @DisplayName("Configuration Tests")
    class ConfigurationTests {

        @Test
        @DisplayName("Application should start with proper configuration")
        void applicationShouldStartWithProperConfiguration() {
            // This test passes if the application started successfully
            // Additional configuration checks can be added here
            given()
                .when()
                .get("/q/health/ready")
                .then()
                .statusCode(200);
        }
    }
}