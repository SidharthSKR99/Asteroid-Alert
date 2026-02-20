-- Enable UUID generation
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ============================================
-- ORGANIZATIONS
-- ============================================
CREATE TABLE organizations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(100) UNIQUE NOT NULL,
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================
-- ROLES & PERMISSIONS (RBAC)
-- ============================================
CREATE TABLE roles (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name VARCHAR(50) UNIQUE NOT NULL,
    description VARCHAR(255)
);

CREATE TABLE permissions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name VARCHAR(100) UNIQUE NOT NULL,
    description VARCHAR(255)
);

CREATE TABLE role_permissions (
    role_id UUID REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

-- ============================================
-- USERS
-- ============================================
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================
-- USER ↔ ORGANIZATION (many-to-many with role)
-- ============================================
CREATE TABLE user_organizations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id),
    joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, organization_id)
);

-- ============================================
-- ASTEROIDS (NASA data, scoped to organization)
-- ============================================
CREATE TABLE asteroids (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    organization_id UUID REFERENCES organizations(id),
    neo_reference_id VARCHAR(50) NOT NULL,
    name VARCHAR(255) NOT NULL,
    nasa_jpl_url TEXT,
    absolute_magnitude_h DECIMAL(10,4),
    estimated_diameter_min_km DECIMAL(15,6),
    estimated_diameter_max_km DECIMAL(15,6),
    is_potentially_hazardous BOOLEAN DEFAULT false,
    is_sentry_object BOOLEAN DEFAULT false,
    close_approach_date DATE,
    close_approach_date_full TIMESTAMP,
    relative_velocity_kph DECIMAL(15,4),
    miss_distance_km DECIMAL(20,4),
    orbiting_body VARCHAR(50) DEFAULT 'Earth',
    risk_score INTEGER DEFAULT 0,
    risk_level VARCHAR(20) DEFAULT 'MINIMAL',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (organization_id, neo_reference_id)
);

-- ============================================
-- ALERT CONFIGURATIONS (org-scoped rules)
-- ============================================
CREATE TABLE alert_configurations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    organization_id UUID REFERENCES organizations(id),
    name VARCHAR(255) NOT NULL,
    hazardous_only BOOLEAN DEFAULT true,
    min_diameter_km DECIMAL(10,4),
    max_miss_distance_km DECIMAL(20,4),
    severity VARCHAR(20) DEFAULT 'MEDIUM',
    is_active BOOLEAN DEFAULT true,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================
-- ALERT HISTORY (org-scoped triggered alerts)
-- ============================================
CREATE TABLE alert_history (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    organization_id UUID REFERENCES organizations(id),
    configuration_id UUID REFERENCES alert_configurations(id),
    asteroid_id UUID REFERENCES asteroids(id),
    severity VARCHAR(20) NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT,
    is_dismissed BOOLEAN DEFAULT false,
    dismissed_by UUID REFERENCES users(id),
    dismissed_at TIMESTAMP,
    dismiss_reason TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================
-- ROW-LEVEL SECURITY (RLS)
-- ============================================
-- RLS policies ensure data isolation at the DB level.
-- App sets current org via: SET LOCAL app.current_org_id = '<uuid>';

ALTER TABLE asteroids ENABLE ROW LEVEL SECURITY;
ALTER TABLE alert_configurations ENABLE ROW LEVEL SECURITY;
ALTER TABLE alert_history ENABLE ROW LEVEL SECURITY;

CREATE POLICY asteroids_org_isolation ON asteroids
    USING (organization_id = current_setting('app.current_org_id', true)::UUID);

CREATE POLICY alert_config_org_isolation ON alert_configurations
    USING (organization_id = current_setting('app.current_org_id', true)::UUID);

CREATE POLICY alert_history_org_isolation ON alert_history
    USING (organization_id = current_setting('app.current_org_id', true)::UUID);

-- ============================================
-- INDEXES
-- ============================================
CREATE INDEX idx_asteroids_org ON asteroids(organization_id);
CREATE INDEX idx_asteroids_hazardous ON asteroids(is_potentially_hazardous);
CREATE INDEX idx_asteroids_neo_ref ON asteroids(neo_reference_id);
CREATE INDEX idx_alert_history_org ON alert_history(organization_id);
CREATE INDEX idx_alert_config_org ON alert_configurations(organization_id);
CREATE INDEX idx_user_org_user ON user_organizations(user_id);
CREATE INDEX idx_user_org_org ON user_organizations(organization_id);

-- ============================================
-- SEED DATA
-- ============================================

-- Demo Organization
INSERT INTO organizations (id, name, slug) VALUES
    ('aaaa1111-1111-1111-1111-111111111111', 'NEOSS Demo Agency', 'demo-org');

-- Roles
INSERT INTO roles (id, name, description) VALUES
    ('bbbb1111-1111-1111-1111-111111111111', 'ADMIN', 'Full system access'),
    ('bbbb2222-2222-2222-2222-222222222222', 'ANALYST', 'Can view data and manage alerts'),
    ('bbbb3333-3333-3333-3333-333333333333', 'OBSERVER', 'Read-only access'),
    ('bbbb4444-4444-4444-4444-444444444444', 'SECURITY_OFFICER', 'Approves access and dismisses alerts');

-- Permissions
INSERT INTO permissions (id, name, description) VALUES
    ('dddd1111-1111-1111-1111-111111111111', 'ASTEROID_READ', 'View asteroid data'),
    ('dddd2222-2222-2222-2222-222222222222', 'ASTEROID_WRITE', 'Modify asteroid data'),
    ('dddd3333-3333-3333-3333-333333333333', 'ALERT_READ', 'View alerts'),
    ('dddd4444-4444-4444-4444-444444444444', 'ALERT_WRITE', 'Create/modify alert configurations'),
    ('dddd5555-5555-5555-5555-555555555555', 'ALERT_DISMISS', 'Dismiss alerts'),
    ('dddd6666-6666-6666-6666-666666666666', 'USER_MANAGE', 'Manage users'),
    ('dddd7777-7777-7777-7777-777777777777', 'ORG_MANAGE', 'Manage organization settings');

-- Role ↔ Permission mapping
-- ADMIN gets all
INSERT INTO role_permissions (role_id, permission_id) VALUES
    ('bbbb1111-1111-1111-1111-111111111111', 'dddd1111-1111-1111-1111-111111111111'),
    ('bbbb1111-1111-1111-1111-111111111111', 'dddd2222-2222-2222-2222-222222222222'),
    ('bbbb1111-1111-1111-1111-111111111111', 'dddd3333-3333-3333-3333-333333333333'),
    ('bbbb1111-1111-1111-1111-111111111111', 'dddd4444-4444-4444-4444-444444444444'),
    ('bbbb1111-1111-1111-1111-111111111111', 'dddd5555-5555-5555-5555-555555555555'),
    ('bbbb1111-1111-1111-1111-111111111111', 'dddd6666-6666-6666-6666-666666666666'),
    ('bbbb1111-1111-1111-1111-111111111111', 'dddd7777-7777-7777-7777-777777777777');
-- ANALYST gets read + alert management
INSERT INTO role_permissions (role_id, permission_id) VALUES
    ('bbbb2222-2222-2222-2222-222222222222', 'dddd1111-1111-1111-1111-111111111111'),
    ('bbbb2222-2222-2222-2222-222222222222', 'dddd3333-3333-3333-3333-333333333333'),
    ('bbbb2222-2222-2222-2222-222222222222', 'dddd4444-4444-4444-4444-444444444444'),
    ('bbbb2222-2222-2222-2222-222222222222', 'dddd5555-5555-5555-5555-555555555555');
-- OBSERVER gets read-only
INSERT INTO role_permissions (role_id, permission_id) VALUES
    ('bbbb3333-3333-3333-3333-333333333333', 'dddd1111-1111-1111-1111-111111111111'),
    ('bbbb3333-3333-3333-3333-333333333333', 'dddd3333-3333-3333-3333-333333333333');

-- Demo Admin User (password: admin123, BCrypt hashed via pgcrypto)
INSERT INTO users (id, email, password_hash, first_name, last_name) VALUES
    ('cccc1111-1111-1111-1111-111111111111', 'admin@neoss.gov',
     crypt('admin123', gen_salt('bf', 10)),
     'Demo', 'Admin');

-- Link admin to demo org with ADMIN role
INSERT INTO user_organizations (user_id, organization_id, role_id) VALUES
    ('cccc1111-1111-1111-1111-111111111111', 'aaaa1111-1111-1111-1111-111111111111',
     'bbbb1111-1111-1111-1111-111111111111');

-- Default alert configuration for demo org
INSERT INTO alert_configurations (organization_id, name, hazardous_only, severity, created_by) VALUES
    ('aaaa1111-1111-1111-1111-111111111111', 'Hazardous Object Alert', true, 'HIGH',
     'cccc1111-1111-1111-1111-111111111111');
