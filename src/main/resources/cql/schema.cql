-- Authentication Service Cassandra Schema
-- Designed for high-performance authentication workloads with wide-row patterns

-- Create keyspace
CREATE KEYSPACE IF NOT EXISTS auth
WITH REPLICATION = {
    'class': 'NetworkTopologyStrategy',
    'datacenter1': 3
};

USE auth;

-- User authentication with email lookup
CREATE TABLE IF NOT EXISTS users_by_email (
    email text PRIMARY KEY,
    user_id uuid,
    password_hash text,
    password_salt text,
    status text,
    profile_data text,
    created_at timestamp,
    updated_at timestamp,
    version bigint
) WITH compaction = {'class': 'LeveledCompactionStrategy'};

-- Session management with wide-row pattern
CREATE TABLE IF NOT EXISTS sessions_by_user (
    user_id uuid,
    session_id uuid,
    session_token text,
    device_info text,
    created_at timestamp,
    expires_at timestamp,
    last_accessed timestamp,
    status text,
    ip_address text,
    PRIMARY KEY (user_id, session_id)
) WITH CLUSTERING ORDER BY (session_id DESC)
AND default_time_to_live = 86400
AND compaction = {'class': 'TimeWindowCompactionStrategy',
                  'compaction_window_unit': 'HOURS',
                  'compaction_window_size': 4};

-- Refresh tokens with automatic cleanup
CREATE TABLE IF NOT EXISTS refresh_tokens (
    token_hash text PRIMARY KEY,
    user_id uuid,
    token_family uuid,
    expires_at timestamp,
    created_at timestamp,
    last_used timestamp,
    status text,
    device_info text
) WITH default_time_to_live = 2592000
AND compaction = {'class': 'TimeWindowCompactionStrategy',
                  'compaction_window_unit': 'DAYS',
                  'compaction_window_size': 7};

-- Authentication events by date for audit and analytics
CREATE TABLE IF NOT EXISTS auth_events_by_date (
    event_date text,
    event_time timeuuid,
    user_id uuid,
    event_type text,
    email text,
    device_info text,
    ip_address text,
    result text,
    details text,
    PRIMARY KEY (event_date, event_time)
) WITH CLUSTERING ORDER BY (event_time DESC)
AND compaction = {'class': 'TimeWindowCompactionStrategy',
                  'compaction_window_unit': 'DAYS',
                  'compaction_window_size': 1};

-- User lookup by ID for fast access
CREATE TABLE IF NOT EXISTS users_by_id (
    user_id uuid PRIMARY KEY,
    email text,
    profile_data text,
    status text,
    created_at timestamp,
    updated_at timestamp,
    version bigint
) WITH compaction = {'class': 'LeveledCompactionStrategy'};

-- Rate limiting counters
CREATE TABLE IF NOT EXISTS rate_limits (
    identifier text,
    window_start timestamp,
    request_count counter,
    PRIMARY KEY (identifier, window_start)
) WITH compaction = {'class': 'TimeWindowCompactionStrategy',
                     'compaction_window_unit': 'MINUTES',
                     'compaction_window_size': 15};

-- Token blacklist for revoked JWTs
CREATE TABLE IF NOT EXISTS token_blacklist (
    token_id text PRIMARY KEY,
    user_id uuid,
    expires_at timestamp,
    created_at timestamp,
    reason text
) WITH default_time_to_live = 900  -- 15 minutes (JWT max lifetime)
AND compaction = {'class': 'TimeWindowCompactionStrategy',
                  'compaction_window_unit': 'MINUTES',
                  'compaction_window_size': 30};

-- Create indexes for efficient querying
CREATE INDEX IF NOT EXISTS idx_users_by_id_email ON users_by_id (email);
CREATE INDEX IF NOT EXISTS idx_sessions_status ON sessions_by_user (status);
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user_id ON refresh_tokens (user_id);
CREATE INDEX IF NOT EXISTS idx_auth_events_user_id ON auth_events_by_date (user_id);