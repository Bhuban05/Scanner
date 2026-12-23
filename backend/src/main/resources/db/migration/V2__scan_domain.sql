-- Core scan domain. Tables are created now so the dashboard reads real (initially empty)
-- data; the services that populate them arrive in Phases 2-5.

CREATE TABLE targets (
    id                    BIGSERIAL PRIMARY KEY,
    name                  VARCHAR(120) NOT NULL,
    ip_address            VARCHAR(64),
    domain                VARCHAR(255),
    target_type           VARCHAR(20)  NOT NULL,
    description           VARCHAR(1000),
    authorization_status  VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    authorized_by         BIGINT REFERENCES users (id) ON DELETE SET NULL,
    authorized_at         TIMESTAMPTZ,
    created_by            BIGINT REFERENCES users (id) ON DELETE SET NULL,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_targets_type CHECK (target_type IN ('HOST', 'NETWORK', 'DOMAIN', 'WEB_APP')),
    CONSTRAINT ck_targets_auth CHECK (authorization_status IN ('PENDING', 'AUTHORIZED', 'REVOKED')),
    CONSTRAINT ck_targets_address CHECK (ip_address IS NOT NULL OR domain IS NOT NULL)
);
CREATE INDEX idx_targets_name ON targets (name);

-- Explicit approved scope entries (single IP, CIDR range or domain) for a target.
CREATE TABLE target_scopes (
    id          BIGSERIAL PRIMARY KEY,
    target_id   BIGINT       NOT NULL REFERENCES targets (id) ON DELETE CASCADE,
    scope_type  VARCHAR(20)  NOT NULL,
    value       VARCHAR(255) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_scope_type CHECK (scope_type IN ('IP', 'CIDR', 'DOMAIN', 'URL_PREFIX')),
    CONSTRAINT uk_scope UNIQUE (target_id, scope_type, value)
);

CREATE TABLE scans (
    id               BIGSERIAL PRIMARY KEY,
    target_id        BIGINT       NOT NULL REFERENCES targets (id) ON DELETE CASCADE,
    scan_type        VARCHAR(20)  NOT NULL,
    scan_profile     VARCHAR(40)  NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'QUEUED',
    started_at       TIMESTAMPTZ,
    completed_at     TIMESTAMPTZ,
    error_message    VARCHAR(2000),
    created_by       BIGINT REFERENCES users (id) ON DELETE SET NULL,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_scans_type CHECK (scan_type IN ('NETWORK', 'WEB', 'FULL')),
    CONSTRAINT ck_scans_status CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED', 'CANCELLED'))
);
CREATE INDEX idx_scans_target ON scans (target_id);
CREATE INDEX idx_scans_status ON scans (status);
CREATE INDEX idx_scans_created ON scans (created_at DESC);

CREATE TABLE scan_events (
    id          BIGSERIAL PRIMARY KEY,
    scan_id     BIGINT       NOT NULL REFERENCES scans (id) ON DELETE CASCADE,
    level       VARCHAR(10)  NOT NULL DEFAULT 'INFO',
    message     VARCHAR(2000) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_scan_events_scan ON scan_events (scan_id);

CREATE TABLE assets (
    id              BIGSERIAL PRIMARY KEY,
    scan_id         BIGINT       NOT NULL REFERENCES scans (id) ON DELETE CASCADE,
    ip_address      VARCHAR(64)  NOT NULL,
    hostname        VARCHAR(255),
    host_status     VARCHAR(20),
    os_name         VARCHAR(255),
    os_accuracy     INTEGER,
    mac_address     VARCHAR(32),
    -- Analyst-assigned importance (0-100) used by weighted risk scoring.
    importance      INTEGER      NOT NULL DEFAULT 50,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_assets_importance CHECK (importance BETWEEN 0 AND 100),
    CONSTRAINT uk_assets_scan_ip UNIQUE (scan_id, ip_address)
);
CREATE INDEX idx_assets_ip ON assets (ip_address);

CREATE TABLE ports (
    id             BIGSERIAL PRIMARY KEY,
    asset_id       BIGINT      NOT NULL REFERENCES assets (id) ON DELETE CASCADE,
    port_number    INTEGER     NOT NULL,
    protocol       VARCHAR(10) NOT NULL,
    state          VARCHAR(20) NOT NULL,
    service_name   VARCHAR(100),
    product        VARCHAR(255),
    version        VARCHAR(100),
    extra_info     VARCHAR(255),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_ports_number CHECK (port_number BETWEEN 0 AND 65535),
    CONSTRAINT uk_ports UNIQUE (asset_id, port_number, protocol)
);
CREATE INDEX idx_ports_state ON ports (state);

-- Normalised finding. Scanner evidence columns are kept separate from calculated columns.
CREATE TABLE findings (
    id                   BIGSERIAL PRIMARY KEY,
    scan_id              BIGINT       NOT NULL REFERENCES scans (id) ON DELETE CASCADE,
    asset_id             BIGINT REFERENCES assets (id) ON DELETE SET NULL,
    port_id              BIGINT REFERENCES ports (id) ON DELETE SET NULL,
    source               VARCHAR(20)  NOT NULL,
    title                VARCHAR(500) NOT NULL,
    description          TEXT,
    severity             VARCHAR(20)  NOT NULL,
    confidence           VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM',
    evidence             TEXT,
    cve_id               VARCHAR(30),
    cwe_id               VARCHAR(20),
    cvss_score           NUMERIC(3,1),
    affected_url         VARCHAR(2000),
    affected_port        INTEGER,
    parameter            VARCHAR(255),
    remediation          TEXT,
    reference_links      TEXT,
    -- Calculated values (Weighted Risk Scoring, Phase 7)
    severity_input       NUMERIC(5,2),
    confidence_input     NUMERIC(5,2),
    exposure_input       NUMERIC(5,2),
    asset_importance_input NUMERIC(5,2),
    cvss_input           NUMERIC(5,2),
    risk_score           NUMERIC(5,2),
    risk_category        VARCHAR(20),
    status               VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_findings_source CHECK (source IN ('NMAP', 'OWASP_ZAP', 'NVD', 'MANUAL')),
    CONSTRAINT ck_findings_severity CHECK (severity IN ('CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'INFO')),
    CONSTRAINT ck_findings_confidence CHECK (confidence IN ('CONFIRMED', 'HIGH', 'MEDIUM', 'LOW', 'FALSE_POSITIVE')),
    CONSTRAINT ck_findings_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'ACCEPTED_RISK', 'FALSE_POSITIVE')),
    CONSTRAINT ck_findings_risk_cat CHECK (risk_category IS NULL OR risk_category IN ('CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'INFORMATIONAL')),
    CONSTRAINT ck_findings_cvss CHECK (cvss_score IS NULL OR cvss_score BETWEEN 0 AND 10),
    CONSTRAINT ck_findings_risk CHECK (risk_score IS NULL OR risk_score BETWEEN 0 AND 100)
);
CREATE INDEX idx_findings_scan ON findings (scan_id);
CREATE INDEX idx_findings_asset ON findings (asset_id);
CREATE INDEX idx_findings_severity ON findings (severity);
CREATE INDEX idx_findings_status ON findings (status);
CREATE INDEX idx_findings_risk ON findings (risk_score DESC NULLS LAST);
CREATE INDEX idx_findings_cve ON findings (cve_id);
