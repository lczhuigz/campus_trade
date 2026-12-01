-- =====================================================================
-- 校园二手交易平台 - MySQL 8.0 数据库结构
-- 执行方式: mysql -u root -p < sql/01_schema.sql
-- 字符集: utf8mb4 / 存储引擎: InnoDB
-- =====================================================================

CREATE DATABASE IF NOT EXISTS campus_trade
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE campus_trade;

-- ---------------------------------------------------------------------
-- 1. 用户表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    email           VARCHAR(120) NOT NULL COMMENT '邮箱（登录账号）',
    password_hash   VARCHAR(255) NOT NULL COMMENT 'PBKDF2 密码摘要',
    nickname        VARCHAR(50)  NOT NULL COMMENT '昵称',
    avatar          VARCHAR(255) DEFAULT NULL COMMENT '头像地址',
    phone           VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    campus          VARCHAR(50)  DEFAULT NULL COMMENT '所在校区',
    role            VARCHAR(16)  NOT NULL DEFAULT 'USER' COMMENT '角色: USER/ADMIN',
    status          VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE/DISABLED',
    email_verified  TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '邮箱是否已验证',
    last_login_at   DATETIME     DEFAULT NULL COMMENT '最后登录时间',
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email),
    KEY idx_users_status (status),
    KEY idx_users_role (role),
    KEY idx_users_created (created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户表';

-- ---------------------------------------------------------------------
-- 2. 物品分类表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS categories (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    name        VARCHAR(20) NOT NULL COMMENT '分类名称',
    icon        VARCHAR(20) DEFAULT NULL COMMENT '图标（emoji）',
    sort_order  INT         NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前',
    status      VARCHAR(16) NOT NULL DEFAULT 'ENABLED' COMMENT '状态: ENABLED/DISABLED',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_categories_name (name),
    KEY idx_categories_sort (sort_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '物品分类表';

-- ---------------------------------------------------------------------
-- 3. 二手物品表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS items (
    id               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '物品ID',
    user_id          BIGINT        NOT NULL COMMENT '发布者ID',
    category_id      BIGINT        NOT NULL COMMENT '分类ID',
    title            VARCHAR(100)  NOT NULL COMMENT '标题',
    description      TEXT          NOT NULL COMMENT '详细描述',
    price            DECIMAL(10,2) NOT NULL COMMENT '售价',
    original_price   DECIMAL(10,2) DEFAULT NULL COMMENT '原价',
    condition_level  VARCHAR(16)   NOT NULL DEFAULT 'GOOD' COMMENT '成色: NEW/LIKE_NEW/GOOD/FAIR',
    campus           VARCHAR(50)   DEFAULT NULL COMMENT '所在校区',
    location         VARCHAR(100)  DEFAULT NULL COMMENT '交易地点',
    cover_image      VARCHAR(255)  DEFAULT NULL COMMENT '封面图',
    status           VARCHAR(16)   NOT NULL DEFAULT 'ON_SALE' COMMENT '状态: ON_SALE/SOLD/OFF_SHELF',
    audit_status     VARCHAR(16)   NOT NULL DEFAULT 'PENDING' COMMENT '审核: PENDING/APPROVED/REJECTED',
    audit_remark     VARCHAR(200)  DEFAULT NULL COMMENT '审核备注',
    view_count       INT           NOT NULL DEFAULT 0 COMMENT '浏览量',
    favorite_count   INT           NOT NULL DEFAULT 0 COMMENT '收藏数',
    created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    updated_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_items_list (audit_status, status, created_at),
    KEY idx_items_user (user_id, created_at),
    KEY idx_items_category (category_id),
    KEY idx_items_price (price),
    KEY idx_items_condition (condition_level),
    CONSTRAINT fk_items_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_items_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '二手物品表';

-- ---------------------------------------------------------------------
-- 4. 物品附图
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS item_images (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '图片ID',
    item_id     BIGINT       NOT NULL COMMENT '物品ID',
    url         VARCHAR(255) NOT NULL COMMENT '图片地址',
    sort_order  INT          NOT NULL DEFAULT 0 COMMENT '排序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_item_images_item (item_id, sort_order),
    CONSTRAINT fk_item_images_item FOREIGN KEY (item_id) REFERENCES items (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '物品附图';

-- ---------------------------------------------------------------------
-- 5. 收藏表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS favorites (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
    user_id     BIGINT   NOT NULL COMMENT '用户ID',
    item_id     BIGINT   NOT NULL COMMENT '物品ID',
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_favorites_user_item (user_id, item_id),
    KEY idx_favorites_item (item_id),
    CONSTRAINT fk_favorites_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_favorites_item FOREIGN KEY (item_id) REFERENCES items (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '收藏表';

-- ---------------------------------------------------------------------
-- 6. 邮箱验证码
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS email_codes (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '验证码ID',
    email       VARCHAR(120) NOT NULL COMMENT '邮箱',
    code        VARCHAR(10)  NOT NULL COMMENT '6 位验证码',
    purpose     VARCHAR(16)  NOT NULL COMMENT '用途: REGISTER/RESET',
    expires_at  DATETIME     NOT NULL COMMENT '过期时间',
    used        TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否已使用',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
    PRIMARY KEY (id),
    KEY idx_email_codes_lookup (email, purpose, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '邮箱验证码';

-- ---------------------------------------------------------------------
-- 7. 第三方账号绑定（微信 / QQ）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS third_party_accounts (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT       NOT NULL COMMENT '本站用户ID',
    provider    VARCHAR(16)  NOT NULL COMMENT '平台: WECHAT/QQ',
    open_id     VARCHAR(128) NOT NULL COMMENT '平台 openid',
    union_id    VARCHAR(128) DEFAULT NULL COMMENT '平台 unionid',
    nickname    VARCHAR(100) DEFAULT NULL COMMENT '平台昵称',
    avatar      VARCHAR(255) DEFAULT NULL COMMENT '平台头像',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '绑定时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tpa_provider_openid (provider, open_id),
    UNIQUE KEY uk_tpa_user_provider (user_id, provider),
    CONSTRAINT fk_tpa_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '第三方账号绑定';

-- ---------------------------------------------------------------------
-- 8. 后台操作日志
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_logs (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    admin_id     BIGINT       DEFAULT NULL COMMENT '操作管理员ID',
    action       VARCHAR(40)  NOT NULL COMMENT '动作编码',
    target_type  VARCHAR(20)  DEFAULT NULL COMMENT '目标类型: USER/ITEM/CATEGORY',
    target_id    BIGINT       DEFAULT NULL COMMENT '目标ID',
    detail       VARCHAR(500) DEFAULT NULL COMMENT '操作详情',
    ip           VARCHAR(64)  DEFAULT NULL COMMENT '操作 IP',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (id),
    KEY idx_audit_logs_action (action, created_at),
    KEY idx_audit_logs_admin (admin_id),
    CONSTRAINT fk_audit_logs_admin FOREIGN KEY (admin_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '后台操作日志';
