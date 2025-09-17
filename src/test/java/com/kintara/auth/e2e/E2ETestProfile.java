package com.kintara.auth.e2e;

import io.quarkus.test.junit.QuarkusTestProfile;

import java.util.Map;

public class E2ETestProfile implements QuarkusTestProfile {

    @Override
    public Map<String, String> getConfigOverrides() {
        var config = new java.util.HashMap<String, String>();

        // Database configuration
        config.put("quarkus.cassandra.contact-points", "localhost:9042");
        config.put("quarkus.cassandra.local-datacenter", "datacenter1");
        config.put("quarkus.cassandra.keyspace", "e2e_test_kintara_auth");

        // Kafka configuration
        config.put("kafka.bootstrap.servers", "localhost:9092");

        // Logging configuration for cleaner test output
        config.put("quarkus.log.category.\"com.datastax.oss.driver\".level", "WARN");
        config.put("quarkus.log.category.\"io.netty\".level", "WARN");
        config.put("quarkus.log.category.\"org.apache.kafka\".level", "WARN");

        // Security configuration
        config.put("mp.jwt.verify.publickey.location", "META-INF/resources/test-publickey.pem");
        config.put("mp.jwt.verify.issuer", "https://test-issuer.com");

        // Health check configuration
        config.put("quarkus.smallrye-health.root-path", "/q/health");

        // Development services disabled for E2E tests
        config.put("quarkus.devservices.enabled", "false");

        // Test specific configurations
        config.put("quarkus.test.continuous-testing", "disabled");
        config.put("quarkus.test.display-test-output", "true");

        return config;
    }

    @Override
    public String getConfigProfile() {
        return "e2e-test";
    }

    @Override
    public boolean disableGlobalTestResources() {
        return true; // We manage our own containers
    }
}