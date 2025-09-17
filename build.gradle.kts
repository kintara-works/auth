plugins {
    java
    id("io.quarkus") version "3.26.3"
    id("org.gradle.test-retry") version "1.5.8"

    // Static Analysis
    id("checkstyle")
    id("pmd")
    id("com.github.spotbugs") version "5.2.5"

    // Coverage
    id("jacoco")
    id("info.solidsoft.pitest") version "1.15.0"
}

repositories {
    mavenCentral()
    mavenLocal()
}

val quarkusPlatformGroupId: String by project
val quarkusPlatformArtifactId: String by project
val quarkusPlatformVersion: String by project

dependencies {
    // Quarkus Platform BOM
    implementation(platform("${quarkusPlatformGroupId}:${quarkusPlatformArtifactId}:${quarkusPlatformVersion}"))
    implementation(platform("org.testcontainers:testcontainers-bom:1.19.1"))

    // Quarkus Core
    implementation("io.quarkus:quarkus-arc")
    implementation("io.quarkus:quarkus-rest")
    implementation("io.quarkus:quarkus-rest-jackson")

    // GraphQL
    implementation("io.quarkus:quarkus-smallrye-graphql")

    // OpenAPI/Swagger
    implementation("io.quarkus:quarkus-smallrye-openapi")

    // JWT Security
    implementation("io.quarkus:quarkus-smallrye-jwt")
    implementation("io.quarkus:quarkus-smallrye-jwt-build")
    implementation("io.quarkus:quarkus-security")
    implementation("io.quarkus:quarkus-security-jpa")

    // Validation
    implementation("io.quarkus:quarkus-hibernate-validator")

    // Cassandra
    implementation("com.datastax.oss.quarkus:cassandra-quarkus-client:1.3.0")

    // HashiCorp Vault
    implementation("io.quarkiverse.vault:quarkus-vault:3.1.0")

    // Reactive Messaging / Kafka
    implementation("io.quarkus:quarkus-messaging-kafka")

    // Metrics & Monitoring
    implementation("io.quarkus:quarkus-micrometer-registry-prometheus")
    implementation("io.quarkus:quarkus-smallrye-health")

    // Rate Limiting
    implementation("io.quarkus:quarkus-redis-client")

    // Configuration
    implementation("io.quarkus:quarkus-config-yaml")

    // Password Hashing
    implementation("de.mkammerer:argon2-jvm:2.11")

    // Logging
    implementation("io.quarkus:quarkus-logging-json")

    // Container Image
    implementation("io.quarkus:quarkus-container-image-jib")

    // Kubernetes
    implementation("io.quarkus:quarkus-kubernetes")
    implementation("io.quarkus:quarkus-kubernetes-config")

    // Testing Dependencies
    testImplementation("io.quarkus:quarkus-junit5")
    testImplementation("io.rest-assured:rest-assured")
    testImplementation("io.quarkus:quarkus-jacoco")

    // TestContainers
    testImplementation("org.testcontainers:cassandra")
    testImplementation("org.testcontainers:vault")
    testImplementation("org.testcontainers:kafka")
    testImplementation("org.testcontainers:junit-jupiter")

    // Contract Testing
    testImplementation("au.com.dius.pact.consumer:junit5:4.6.4")
    testImplementation("au.com.dius.pact.provider:junit5:4.6.4")

    // Mock Testing
    testImplementation("org.mockito:mockito-core")
    testImplementation("org.mockito:mockito-junit-jupiter")
    testImplementation("org.wiremock:wiremock:3.3.1")

    // AssertJ for better assertions
    testImplementation("org.assertj:assertj-core")

    // Performance Testing
    testImplementation("io.gatling.highcharts:gatling-charts-highcharts:3.11.5")
}

group = "com.kintara.auth"
version = "1.0.0"

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-parameters")
    // Note: Java 24 preview features would be: --enable-preview
    // options.compilerArgs.add("--enable-preview")
}

// Test Configuration
tasks.test {
    systemProperty("java.util.logging.manager", "org.jboss.logmanager.LogManager")
    useJUnitPlatform()

    // Test retry configuration
    retry {
        maxRetries.set(2)
        maxFailures.set(3)
    }

    // Parallel execution
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).takeIf { it > 0 } ?: 1
}

// Integration Tests
tasks.register<Test>("integrationTest") {
    description = "Runs integration tests"
    group = "verification"

    useJUnitPlatform {
        includeTags("integration")
    }

    systemProperty("java.util.logging.manager", "org.jboss.logmanager.LogManager")
    shouldRunAfter(tasks.test)
}

// Contract Tests
tasks.register<Test>("contractTest") {
    description = "Runs contract tests"
    group = "verification"

    useJUnitPlatform {
        includeTags("contract")
    }

    shouldRunAfter(tasks.test)
}

// E2E Tests
tasks.register<Test>("e2eTest") {
    description = "Runs end-to-end tests"
    group = "verification"

    useJUnitPlatform {
        includeTags("e2e")
    }

    shouldRunAfter(tasks.integrationTest)
}

// JaCoCo Configuration
jacoco {
    toolVersion = "0.8.11"
}

tasks.jacocoTestReport {
    dependsOn(tasks.test, tasks.integrationTest)

    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }

    executionData.setFrom(
        fileTree(layout.buildDirectory.dir("jacoco")).include("**/*.exec")
    )

    classDirectories.setFrom(
        files(classDirectories.files.map {
            fileTree(it) {
                exclude(
                    "**/AuthServiceApplication.class",
                    "**/config/**",
                    "**/dto/**",
                    "**/types/**"
                )
            }
        })
    )
}

tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.jacocoTestReport)

    violationRules {
        rule {
            limit {
                minimum = "0.80".toBigDecimal()
                counter = "INSTRUCTION"
                value = "COVEREDRATIO"
            }
            limit {
                minimum = "0.80".toBigDecimal()
                counter = "BRANCH"
                value = "COVEREDRATIO"
            }
        }
    }
}

// Checkstyle Configuration
checkstyle {
    toolVersion = "10.12.4"
    configFile = file("checkstyle.xml")
    isIgnoreFailures = false
    maxWarnings = 0
    maxErrors = 0
}

tasks.checkstyleMain {
    source = fileTree("src/main/java")
}

tasks.checkstyleTest {
    source = fileTree("src/test/java")
}

// PMD Configuration
pmd {
    toolVersion = "6.55.0"
    isConsoleOutput = true
    isIgnoreFailures = false
    ruleSetFiles = files("pmd-ruleset.xml")
    ruleSets = listOf() // Use custom ruleset file instead
}

// SpotBugs Configuration
spotbugs {
    toolVersion = "4.8.2"
    effort = com.github.spotbugs.snom.Effort.MAX
    reportLevel = com.github.spotbugs.snom.Confidence.LOW
    includeFilter = file("spotbugs-security.xml")
}

tasks.spotbugsMain {
    reports.create("html")
    reports.create("xml")
}

// Pitest (Mutation Testing) Configuration
pitest {
    targetClasses.set(setOf("com.kintara.auth.domain.*", "com.kintara.auth.application.*"))
    targetTests.set(setOf("com.kintara.auth.*"))
    mutationThreshold.set(80)
    coverageThreshold.set(90)
    threads.set(Runtime.getRuntime().availableProcessors())
    outputFormats.set(setOf("HTML", "XML"))
    timestampedReports.set(false)
}

// Test Orchestrator Task
tasks.register<JavaExec>("testOrchestrator") {
    description = "Runs the test orchestrator"
    group = "verification"

    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.kintara.auth.TestOrchestrator")

    systemProperty("test.orchestrator.verbose", project.findProperty("test.orchestrator.verbose") ?: "false")
}

// Quality Assurance Task
tasks.register("qualityCheck") {
    description = "Runs all quality checks"
    group = "verification"

    dependsOn(
        tasks.checkstyleMain,
        tasks.checkstyleTest,
        tasks.pmdMain,
        tasks.spotbugsMain,
        tasks.test,
        tasks.integrationTest,
        tasks.jacocoTestCoverageVerification
    )
}

// CI Task
tasks.register("ci") {
    description = "Runs CI pipeline checks"
    group = "verification"

    dependsOn(
        tasks.build,
        tasks.test,
        tasks.integrationTest,
        tasks.jacocoTestReport,
        "qualityCheck"
    )
}

// Development convenience tasks
tasks.register("devTest") {
    description = "Runs tests suitable for development (fast feedback)"
    group = "verification"

    dependsOn(tasks.test)
}

tasks.register("fullTest") {
    description = "Runs all tests including integration and E2E"
    group = "verification"

    dependsOn(
        tasks.test,
        tasks.integrationTest,
        tasks.contractTest,
        tasks.e2eTest
    )
}

// Gradle wrapper
tasks.wrapper {
    gradleVersion = "8.5"
    distributionType = Wrapper.DistributionType.BIN
}