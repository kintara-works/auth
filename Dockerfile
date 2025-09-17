# Multi-stage Dockerfile for Quarkus Authentication Service
# Supports JVM, native builds, and comprehensive testing

# Build stage with testing support
FROM maven:3.9.5-eclipse-temurin-21 AS build

WORKDIR /build

# Install additional tools for testing
RUN apt-get update && apt-get install -y \
    curl \
    docker.io \
    && rm -rf /var/lib/apt/lists/*

# Copy Maven files first (for better layer caching)
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .
RUN chmod +x mvnw

# Copy static analysis configurations
COPY checkstyle.xml .
COPY pmd-ruleset.xml .
COPY spotbugs-security.xml .

# Download dependencies (cached layer)
RUN mvn dependency:go-offline -q

# Copy source code and test configurations
COPY src ./src
COPY verify-test-suite.sh .

# Build arguments
ARG BUILD_TYPE=jvm
ARG RUN_TESTS=false
ARG QA_PROFILE=false

# Make verification script executable
RUN chmod +x verify-test-suite.sh

# Run comprehensive test suite if requested
RUN if [ "$RUN_TESTS" = "true" ] ; then \
        echo "Running comprehensive test suite..." && \
        if [ "$QA_PROFILE" = "true" ] ; then \
            mvn verify -P quality-assurance -Dcheckstyle.failOnViolation=false -Dpmd.failOnViolation=false -Dspotbugs.failOnError=false ; \
        else \
            mvn test -Dcheckstyle.skip -Dpmd.skip -Dspotbugs.skip ; \
        fi \
    fi

# Build the application
RUN if [ "$BUILD_TYPE" = "native" ] ; then \
        mvn package -Dnative -Dquarkus.native.container-build=true -DskipTests ; \
    else \
        mvn package -DskipTests ; \
    fi

# Ensure test report directories exist for copying
RUN mkdir -p /build/target/site /build/target/surefire-reports

# Runtime stage for JVM builds
FROM registry.access.redhat.com/ubi8/openjdk-21:1.19 AS jvm-runtime

ENV LANGUAGE='en_US:en' \
    JAVA_OPTS_APPEND="-Dquarkus.http.host=0.0.0.0 -Djava.util.logging.manager=org.jboss.logmanager.LogManager" \
    JAVA_APP_JAR="/deployments/quarkus-run.jar"

# Install required tools
USER root
RUN microdnf install -y ca-certificates curl && microdnf clean all

# Copy application files
COPY --from=build --chown=185 /build/target/quarkus-app/lib/ /deployments/lib/
COPY --from=build --chown=185 /build/target/quarkus-app/*.jar /deployments/
COPY --from=build --chown=185 /build/target/quarkus-app/app/ /deployments/app/
COPY --from=build --chown=185 /build/target/quarkus-app/quarkus/ /deployments/quarkus/

# Copy test reports and coverage data if available
RUN mkdir -p /deployments/reports /deployments/test-reports
COPY --from=build /build/target/site/ /deployments/reports/
COPY --from=build /build/target/surefire-reports/ /deployments/test-reports/

# Enhanced health check with more endpoints
HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3 \
    CMD curl -f http://localhost:8080/q/health/ready && \
        curl -f http://localhost:8080/q/health/live || exit 1

EXPOSE 8080
USER 185

ENTRYPOINT ["/opt/jboss/container/java/run/run-java.sh"]

# Runtime stage for Native builds
FROM quay.io/quarkus/quarkus-micro-image:2.0 AS native-runtime

WORKDIR /work/
RUN chown 1001 /work \
    && chmod "g+rwX" /work \
    && chown 1001:root /work

# Copy native executable
COPY --from=build --chown=1001 /build/target/*-runner /work/application

# Health check for native
HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
    CMD curl -f http://localhost:8080/q/health/ready || exit 1

EXPOSE 8080
USER 1001

ENTRYPOINT ["./application", "-Dquarkus.http.host=0.0.0.0"]

# Testing stage - for running tests in containerized environment
FROM build AS test-runner

WORKDIR /build

# Install Docker for Testcontainers support
RUN curl -fsSL https://get.docker.com -o get-docker.sh && \
    sh get-docker.sh && \
    rm get-docker.sh

# Set up test environment
ENV TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal
ENV TESTCONTAINERS_RYUK_DISABLED=true

# Expose test result volume
VOLUME ["/build/target"]

# Test orchestrator command
CMD ["./verify-test-suite.sh"]

# Final stage selection based on build argument
FROM ${BUILD_TYPE:-jvm}-runtime AS final