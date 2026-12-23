-- Phase 6-8 support tables (MySQL 8).

-- Network connections between assets of the same scan, used to build the BFS/DFS graph.
-- Only evidence-based (DISCOVERED, e.g. traceroute) or analyst-entered (MODELLED) links are stored;
-- the application never invents connections. asset_a_id is always the smaller id.
CREATE TABLE asset_links (
    id          BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    asset_a_id  BIGINT        NOT NULL,
    asset_b_id  BIGINT        NOT NULL,
    source      VARCHAR(20)   NOT NULL,
    note        VARCHAR(500),
    created_by  BIGINT,
    created_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT ck_asset_links_source CHECK (source IN ('DISCOVERED', 'MODELLED')),
    CONSTRAINT ck_asset_links_order CHECK (asset_a_id < asset_b_id),
    CONSTRAINT uk_asset_links UNIQUE (asset_a_id, asset_b_id),
    CONSTRAINT fk_asset_links_a FOREIGN KEY (asset_a_id) REFERENCES assets (id) ON DELETE CASCADE,
    CONSTRAINT fk_asset_links_b FOREIGN KEY (asset_b_id) REFERENCES assets (id) ON DELETE CASCADE,
    CONSTRAINT fk_asset_links_user FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Analyst decisions on pairs suggested by TF-IDF + cosine similarity. Findings are never deleted.
CREATE TABLE similarity_reviews (
    id               BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    finding_low_id   BIGINT        NOT NULL,
    finding_high_id  BIGINT        NOT NULL,
    status           VARCHAR(30)   NOT NULL,
    note             VARCHAR(500),
    reviewed_by      BIGINT,
    reviewed_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT ck_similarity_reviews_status CHECK (status IN ('CONFIRMED_DUPLICATE', 'NOT_DUPLICATE')),
    CONSTRAINT ck_similarity_reviews_order CHECK (finding_low_id < finding_high_id),
    CONSTRAINT uk_similarity_reviews UNIQUE (finding_low_id, finding_high_id),
    CONSTRAINT fk_similarity_reviews_low FOREIGN KEY (finding_low_id) REFERENCES findings (id) ON DELETE CASCADE,
    CONSTRAINT fk_similarity_reviews_high FOREIGN KEY (finding_high_id) REFERENCES findings (id) ON DELETE CASCADE,
    CONSTRAINT fk_similarity_reviews_user FOREIGN KEY (reviewed_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
