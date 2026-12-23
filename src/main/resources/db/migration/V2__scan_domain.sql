-- Core scan domain (MySQL 8). Created now so the dashboard reads real (initially empty)
-- data; the services that fill these tables arrive in Phases 2-5.

CREATE TABLE targets (
    id                    BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name                  VARCHAR(120)  NOT NULL,
    ip_address            VARCHAR(64),
    domain                VARCHAR(255),
    target_type           VARCHAR(20)   NOT NULL,
    description           VARCHAR(1000),
    authorization_status  VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    authorized_by         BIGINT,
    authorized_at         DATETIME(6),
    created_by            BIGINT,
    created_at            DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at            DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT ck_targets_type CHECK (target_type IN ('HOST', 'NETWORK', 'DOMAIN', 'WEB_APP')),
    CONSTRAINT ck_targets_auth CHECK (authorization_status IN ('PENDING', 'AUTHORIZED', 'REVOKED')),
    CONSTRAINT ck_targets_address CHECK (ip_address IS NOT NULL OR domain IS NOT NULL),
    CONSTRAINT fk_targets_authorized_by FOREIGN KEY (authorized_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_targets_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_targets_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Approved scope entries (single IP, CIDR range, domain or URL prefix) for a target.
CREATE TABLE target_scopes (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    target_id   BIGINT       NOT NULL,
    scope_type  VARCHAR(20)  NOT NULL,
    value       VARCHAR(255) NOT NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT ck_scope_type CHECK (scope_type IN ('IP', 'CIDR', 'DOMAIN', 'URL_PREFIX')),
    CONSTRAINT uk_scope UNIQUE (target_id, scope_type, value),
    CONSTRAINT fk_scope_target FOREIGN KEY (target_id) REFERENCES targets (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE scans (
    id               BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    target_id        BIGINT        NOT NULL,
    scan_type        VARCHAR(20)   NOT NULL,
    scan_profile     VARCHAR(40)   NOT NULL,
    status           VARCHAR(20)   NOT NULL DEFAULT 'QUEUED',
    started_at       DATETIME(6),
    completed_at     DATETIME(6),
    error_message    VARCHAR(2000),
    created_by       BIGINT,
    created_at       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT ck_scans_type CHECK (scan_type IN ('NETWORK', 'WEB', 'FULL')),
    CONSTRAINT ck_scans_status CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED', 'CANCELLED')),
    CONSTRAINT fk_scans_target FOREIGN KEY (target_id) REFERENCES targets (id) ON DELETE CASCADE,
    CONSTRAINT fk_scans_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_scans_status (status),
    INDEX idx_scans_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE scan_events (
    id          BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    scan_id     BIGINT        NOT NULL,
    level       VARCHAR(10)   NOT NULL DEFAULT 'INFO',
    message     VARCHAR(2000) NOT NULL,
    created_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_scan_events_scan FOREIGN KEY (scan_id) REFERENCES scans (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE assets (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    scan_id         BIGINT       NOT NULL,
    ip_address      VARCHAR(64)  NOT NULL,
    hostname        VARCHAR(255),
    host_status     VARCHAR(20),
    os_name         VARCHAR(255),
    os_accuracy     INT,
    mac_address     VARCHAR(32),
    -- Analyst-assigned importance (0-100) used by weighted risk scoring.
    importance      INT          NOT NULL DEFAULT 50,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT ck_assets_importance CHECK (importance BETWEEN 0 AND 100),
    CONSTRAINT uk_assets_scan_ip UNIQUE (scan_id, ip_address),
    CONSTRAINT fk_assets_scan FOREIGN KEY (scan_id) REFERENCES scans (id) ON DELETE CASCADE,
    INDEX idx_assets_ip (ip_address)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ports (
    id             BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    asset_id       BIGINT       NOT NULL,
    port_number    INT          NOT NULL,
    protocol       VARCHAR(10)  NOT NULL,
    state          VARCHAR(20)  NOT NULL,
    service_name   VARCHAR(100),
    product        VARCHAR(255),
    version        VARCHAR(100),
    extra_info     VARCHAR(255),
    created_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT ck_ports_number CHECK (port_number BETWEEN 0 AND 65535),
    CONSTRAINT uk_ports UNIQUE (asset_id, port_number, protocol),
    CONSTRAINT fk_ports_asset FOREIGN KEY (asset_id) REFERENCES assets (id) ON DELETE CASCADE,
    INDEX idx_ports_state (state)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Normalised finding. Scanner evidence columns are kept separate from calculated columns.
CREATE TABLE findings (
    id                     BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    scan_id                BIGINT        NOT NULL,
    asset_id               BIGINT,
    port_id                BIGINT,
    -- Scanner evidence
    source                 VARCHAR(20)   NOT NULL,
    title                  VARCHAR(500)  NOT NULL,
    description            TEXT,
    severity               VARCHAR(20)   NOT NULL,
    confidence             VARCHAR(20)   NOT NULL DEFAULT 'MEDIUM',
    evidence               TEXT,
    cve_id                 VARCHAR(30),
    cwe_id                 VARCHAR(20),
    cvss_score             DECIMAL(3,1),
    affected_url           VARCHAR(2000),
    affected_port          INT,
    parameter              VARCHAR(255),
    remediation            TEXT,
    reference_links        TEXT,
    -- Calculated values (Weighted Risk Scoring, Phase 7)
    severity_input         DECIMAL(5,2),
    confidence_input       DECIMAL(5,2),
    exposure_input         DECIMAL(5,2),
    asset_importance_input DECIMAL(5,2),
    cvss_input             DECIMAL(5,2),
    risk_score             DECIMAL(5,2),
    risk_category          VARCHAR(20),
    -- Workflow
    status                 VARCHAR(20)   NOT NULL DEFAULT 'OPEN',
    created_at             DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at             DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT ck_findings_source CHECK (source IN ('NMAP', 'OWASP_ZAP', 'NVD', 'MANUAL')),
    CONSTRAINT ck_findings_severity CHECK (severity IN ('CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'INFO')),
    CONSTRAINT ck_findings_confidence CHECK (confidence IN ('CONFIRMED', 'HIGH', 'MEDIUM', 'LOW', 'FALSE_POSITIVE')),
    CONSTRAINT ck_findings_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'ACCEPTED_RISK', 'FALSE_POSITIVE')),
    CONSTRAINT ck_findings_risk_cat CHECK (risk_category IS NULL OR risk_category IN ('CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'INFORMATIONAL')),
    CONSTRAINT ck_findings_cvss CHECK (cvss_score IS NULL OR cvss_score BETWEEN 0 AND 10),
    CONSTRAINT ck_findings_risk CHECK (risk_score IS NULL OR risk_score BETWEEN 0 AND 100),
    CONSTRAINT fk_findings_scan FOREIGN KEY (scan_id) REFERENCES scans (id) ON DELETE CASCADE,
    CONSTRAINT fk_findings_asset FOREIGN KEY (asset_id) REFERENCES assets (id) ON DELETE SET NULL,
    CONSTRAINT fk_findings_port FOREIGN KEY (port_id) REFERENCES ports (id) ON DELETE SET NULL,
    INDEX idx_findings_severity (severity),
    INDEX idx_findings_status (status),
    INDEX idx_findings_risk (risk_score),
    INDEX idx_findings_cve (cve_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
