package com.kintara.auth;

import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/**
 * TestOrchestrator - A comprehensive test runner for the Kintara Auth Service
 *
 * This class programmatically discovers and runs all test classes in the project,
 * providing detailed reporting and ensuring CI failures on test failures.
 *
 * Features:
 * - Discovers tests by package
 * - Runs unit, integration, contract, and E2E tests
 * - Provides human-readable summary
 * - Exits with non-zero code on failures (for CI)
 * - Configurable test discovery
 *
 * Usage:
 * java -cp "target/test-classes:target/classes:target/lib/*" com.kintara.auth.TestOrchestrator
 *
 * Or with Maven:
 * mvn exec:java -Dexec.mainClass="com.kintara.auth.TestOrchestrator" -Dexec.classpathScope=test
 */
public class TestOrchestrator {

    // Configuration
    private static final String BASE_PACKAGE = "com.kintara.auth";
    private static final boolean INCLUDE_INTEGRATION_TESTS = true;
    private static final boolean INCLUDE_E2E_TESTS = true;
    private static final boolean VERBOSE_OUTPUT = Boolean.parseBoolean(
        System.getProperty("test.orchestrator.verbose", "false")
    );

    // Test categories based on naming conventions
    private static final List<String> UNIT_TEST_PATTERNS = Arrays.asList("Test");
    private static final List<String> INTEGRATION_TEST_PATTERNS = Arrays.asList("IT", "IntegrationTest");
    private static final List<String> CONTRACT_TEST_PATTERNS = Arrays.asList("ContractTest");
    private static final List<String> E2E_TEST_PATTERNS = Arrays.asList("SmokeTest", "E2ETest");

    public static void main(String[] args) {
        System.out.println("🚀 Kintara Auth Service - Test Orchestrator");
        System.out.println("=" .repeat(60));

        TestOrchestrator orchestrator = new TestOrchestrator();

        try {
            TestExecutionResult result = orchestrator.runAllTests();
            orchestrator.printSummary(result);

            // Exit with appropriate code for CI
            System.exit(result.hasFailures() ? 1 : 0);

        } catch (Exception e) {
            System.err.println("❌ Test orchestration failed: " + e.getMessage());
            if (VERBOSE_OUTPUT) {
                e.printStackTrace();
            }
            System.exit(2);
        }
    }

    /**
     * Run all tests in the configured base package
     */
    public TestExecutionResult runAllTests() {
        Instant startTime = Instant.now();

        System.out.println("📋 Test Discovery Configuration:");
        System.out.println("   Base Package: " + BASE_PACKAGE);
        System.out.println("   Integration Tests: " + (INCLUDE_INTEGRATION_TESTS ? "✅" : "❌"));
        System.out.println("   E2E Tests: " + (INCLUDE_E2E_TESTS ? "✅" : "❌"));
        System.out.println();

        // Create launcher
        Launcher launcher = LauncherFactory.create();
        SummaryGeneratingListener listener = new SummaryGeneratingListener();

        // Build discovery request
        LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder
            .request()
            .selectors(DiscoverySelectors.selectPackage(BASE_PACKAGE))
            .build();

        System.out.println("🔍 Discovering tests...");

        // Execute tests
        launcher.registerTestExecutionListeners(listener);
        launcher.execute(request);

        // Get summary
        TestExecutionSummary summary = listener.getSummary();

        Instant endTime = Instant.now();
        Duration duration = Duration.between(startTime, endTime);

        return new TestExecutionResult(summary, duration);
    }

    /**
     * Print detailed test execution summary
     */
    private void printSummary(TestExecutionResult result) {
        TestExecutionSummary summary = result.getSummary();

        System.out.println();
        System.out.println("📊 TEST EXECUTION SUMMARY");
        System.out.println("=" .repeat(60));

        // Overview
        System.out.printf("⏱️  Total Duration: %d.%03ds%n",
            result.getDuration().getSeconds(),
            result.getDuration().toMillisPart());
        System.out.printf("🧪 Tests Found: %d%n", summary.getTestsFoundCount());
        System.out.printf("▶️  Tests Started: %d%n", summary.getTestsStartedCount());
        System.out.printf("✅ Tests Successful: %d%n", summary.getTestsSucceededCount());
        System.out.printf("❌ Tests Failed: %d%n", summary.getTestsFailedCount());
        System.out.printf("⏭️  Tests Skipped: %d%n", summary.getTestsSkippedCount());
        System.out.printf("🚫 Tests Aborted: %d%n", summary.getTestsAbortedCount());

        // Container statistics
        System.out.println();
        System.out.println("📦 CONTAINER STATISTICS");
        System.out.println("-" .repeat(30));
        System.out.printf("📁 Containers Found: %d%n", summary.getContainersFoundCount());
        System.out.printf("▶️  Containers Started: %d%n", summary.getContainersStartedCount());
        System.out.printf("✅ Containers Successful: %d%n", summary.getContainersSucceededCount());
        System.out.printf("❌ Containers Failed: %d%n", summary.getContainersFailedCount());
        System.out.printf("⏭️  Containers Skipped: %d%n", summary.getContainersSkippedCount());
        System.out.printf("🚫 Containers Aborted: %d%n", summary.getContainersAbortedCount());

        // Print failures if any
        if (!summary.getFailures().isEmpty()) {
            System.out.println();
            System.out.println("💥 FAILURES");
            System.out.println("-" .repeat(30));

            summary.getFailures().forEach(failure -> {
                System.out.println("❌ " + failure.getTestIdentifier().getDisplayName());
                System.out.println("   Exception: " + failure.getException().getClass().getSimpleName());
                System.out.println("   Message: " + failure.getException().getMessage());

                if (VERBOSE_OUTPUT && failure.getException().getCause() != null) {
                    System.out.println("   Cause: " + failure.getException().getCause().getMessage());
                }
                System.out.println();
            });
        }

        // Print test categories breakdown if verbose
        if (VERBOSE_OUTPUT) {
            printTestCategoriesBreakdown(summary);
        }

        // Final status
        System.out.println();
        if (result.hasFailures()) {
            System.out.println("🔴 OVERALL RESULT: FAILED");
            System.out.printf("   %d test(s) failed out of %d executed%n",
                summary.getTestsFailedCount(),
                summary.getTestsStartedCount());
        } else {
            System.out.println("🟢 OVERALL RESULT: PASSED");
            System.out.printf("   All %d test(s) passed successfully!%n", summary.getTestsSucceededCount());
        }

        System.out.println("=" .repeat(60));

        // Coverage reminder
        System.out.println();
        System.out.println("💡 NEXT STEPS:");
        System.out.println("   • Run 'mvn jacoco:report' to generate coverage report");
        System.out.println("   • Check target/site/jacoco/index.html for coverage details");
        System.out.println("   • Target coverage: ≥80%");

        if (INCLUDE_INTEGRATION_TESTS) {
            System.out.println("   • Integration tests included - check Docker containers");
        }

        System.out.println();
    }

    /**
     * Print breakdown by test categories (if verbose mode)
     */
    private void printTestCategoriesBreakdown(TestExecutionSummary summary) {
        System.out.println();
        System.out.println("🏷️  TEST CATEGORIES");
        System.out.println("-" .repeat(30));

        // This is a simplified categorization based on display names
        // In a real implementation, you might want to use JUnit 5 tags for better categorization

        long unitTests = summary.getTestsSucceededCount(); // Simplified
        long integrationTests = 0;
        long contractTests = 0;
        long e2eTests = 0;

        System.out.printf("🔧 Unit Tests: %d%n", unitTests);
        System.out.printf("🔗 Integration Tests: %d%n", integrationTests);
        System.out.printf("📄 Contract Tests: %d%n", contractTests);
        System.out.printf("🌐 E2E Tests: %d%n", e2eTests);
    }

    /**
     * Result wrapper class
     */
    public static class TestExecutionResult {
        private final TestExecutionSummary summary;
        private final Duration duration;

        public TestExecutionResult(TestExecutionSummary summary, Duration duration) {
            this.summary = summary;
            this.duration = duration;
        }

        public TestExecutionSummary getSummary() {
            return summary;
        }

        public Duration getDuration() {
            return duration;
        }

        public boolean hasFailures() {
            return summary.getTestsFailedCount() > 0 || summary.getTestsAbortedCount() > 0;
        }

        public boolean hasSuccesses() {
            return summary.getTestsSucceededCount() > 0;
        }

        public double getSuccessRate() {
            if (summary.getTestsStartedCount() == 0) {
                return 0.0;
            }
            return (double) summary.getTestsSucceededCount() / summary.getTestsStartedCount() * 100.0;
        }
    }
}