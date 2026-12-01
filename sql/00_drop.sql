-- =====================================================================
-- 清空数据（仅开发环境使用）
-- =====================================================================
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS audit_logs;
DROP TABLE IF EXISTS third_party_accounts;
DROP TABLE IF EXISTS email_codes;
DROP TABLE IF EXISTS favorites;
DROP TABLE IF EXISTS item_images;
DROP TABLE IF EXISTS items;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;
