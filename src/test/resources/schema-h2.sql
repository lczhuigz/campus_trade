-- =====================================================================
-- 校园二手交易平台 - H2 兼容结构
-- 用途：单元测试 / 集成测试 / 无 MySQL 时的本地演示
-- H2 URL 示例:
--   jdbc:h2:file:./.data/campus_trade;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE
-- =====================================================================

CREATE TABLE IF NOT EXISTS users (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    email           VARCHAR(120) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    nickname        VARCHAR(50)  NOT NULL,
    avatar          VARCHAR(255),
    phone           VARCHAR(20),
    campus          VARCHAR(50),
    role            VARCHAR(16)  NOT NULL DEFAULT 'USER',
    status          VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    email_verified  BOOLEAN      NOT NULL DEFAULT FALSE,
    last_login_at   TIMESTAMP,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_status ON users(status);

CREATE TABLE IF NOT EXISTS categories (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(20) NOT NULL,
    icon        VARCHAR(20),
    sort_order  INT         NOT NULL DEFAULT 0,
    status      VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_categories_name ON categories(name);

CREATE TABLE IF NOT EXISTS items (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id          BIGINT        NOT NULL,
    category_id      BIGINT        NOT NULL,
    title            VARCHAR(100)  NOT NULL,
    description      CLOB          NOT NULL,
    price            DECIMAL(10,2) NOT NULL,
    original_price   DECIMAL(10,2),
    condition_level  VARCHAR(16)   NOT NULL DEFAULT 'GOOD',
    campus           VARCHAR(50),
    location         VARCHAR(100),
    cover_image      VARCHAR(255),
    status           VARCHAR(16)   NOT NULL DEFAULT 'ON_SALE',
    audit_status     VARCHAR(16)   NOT NULL DEFAULT 'PENDING',
    audit_remark     VARCHAR(200),
    view_count       INT           NOT NULL DEFAULT 0,
    favorite_count   INT           NOT NULL DEFAULT 0,
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_items_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_items_category FOREIGN KEY (category_id) REFERENCES categories(id)
);
CREATE INDEX IF NOT EXISTS idx_items_list ON items(audit_status, status, created_at);

CREATE TABLE IF NOT EXISTS item_images (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    item_id     BIGINT       NOT NULL,
    url         VARCHAR(255) NOT NULL,
    sort_order  INT          NOT NULL DEFAULT 0,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_item_images_item FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS favorites (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT   NOT NULL,
    item_id     BIGINT   NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_favorites_user_item UNIQUE (user_id, item_id),
    CONSTRAINT fk_favorites_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_favorites_item FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS email_codes (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    email       VARCHAR(120) NOT NULL,
    code        VARCHAR(10)  NOT NULL,
    purpose     VARCHAR(16)  NOT NULL,
    expires_at  TIMESTAMP    NOT NULL,
    used        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_email_codes_lookup ON email_codes(email, purpose, created_at);

CREATE TABLE IF NOT EXISTS third_party_accounts (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    provider    VARCHAR(16)  NOT NULL,
    open_id     VARCHAR(128) NOT NULL,
    union_id    VARCHAR(128),
    nickname    VARCHAR(100),
    avatar      VARCHAR(255),
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_tpa_provider_openid UNIQUE (provider, open_id),
    CONSTRAINT uk_tpa_user_provider UNIQUE (user_id, provider),
    CONSTRAINT fk_tpa_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    admin_id     BIGINT,
    action       VARCHAR(40)  NOT NULL,
    target_type  VARCHAR(20),
    target_id    BIGINT,
    detail       VARCHAR(500),
    ip           VARCHAR(64),
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_logs_admin FOREIGN KEY (admin_id) REFERENCES users(id) ON DELETE SET NULL
);
