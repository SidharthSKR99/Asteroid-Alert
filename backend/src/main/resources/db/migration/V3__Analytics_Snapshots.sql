-- V3: Analytics Snapshots — persists Kafka consumer analytics to DB
-- Replaces the in-memory BigDecimal fields in AnalyticsConsumer.
-- This allows multi-instance deployments to share analytics state.

CREATE TABLE analytics_snapshots (
    id                   UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id      UUID        NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    snapshot_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    closest_approach_km  DOUBLE PRECISION,
    max_velocity_kph     DOUBLE PRECISION,
    total_updates        BIGINT      NOT NULL DEFAULT 0
);

CREATE INDEX idx_analytics_snapshots_org_id ON analytics_snapshots(organization_id);
CREATE INDEX idx_analytics_snapshots_snapshot_at ON analytics_snapshots(snapshot_at DESC);

-- Row-Level Security (matches existing pattern from V1)
ALTER TABLE analytics_snapshots ENABLE ROW LEVEL SECURITY;

CREATE POLICY analytics_org_isolation ON analytics_snapshots
    USING (organization_id::text = current_setting('app.current_org_id', true));
