package com.kintara.auth.adapter.out.persistence;

import io.quarkus.test.junit.QuarkusTestProfile;

import java.util.Map;

public class CassandraTestProfile implements QuarkusTestProfile {

    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.of(
            "quarkus.cassandra.contact-points", "localhost:9042",
            "quarkus.cassandra.local-datacenter", "datacenter1",
            "quarkus.cassandra.keyspace", "test_kintara_auth",
            "quarkus.log.category.\"com.datastax.oss.driver\".level", "WARN",
            "quarkus.log.category.\"io.netty\".level", "WARN"
        );
    }

    @Override
    public String getConfigProfile() {
        return "test";
    }
}