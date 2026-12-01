-- =====================================================================
-- 校园二手交易平台 - 演示数据（MySQL）
-- 需先执行 01_schema.sql
-- 演示账号：
--   admin@campus.local / Admin@123456   管理员
--   lin@campus.local   / 123456         普通用户
--   chen@campus.local  / 123456         普通用户
--   wang@campus.local  / 123456         普通用户
-- 说明：脚本使用固定主键 + INSERT IGNORE，可重复执行，不会覆盖已有数据。
-- =====================================================================

USE campus_trade;
SET NAMES utf8mb4;

INSERT IGNORE INTO users
(id, email, password_hash, nickname, avatar, phone, campus, role, status, email_verified, last_login_at, created_at, updated_at)
VALUES
(1, 'admin@campus.local', 'pbkdf2_sha256$120000$9v/jK1IlI7jAkP8ZmwVk4A$1GfopGRehmRaCXLUp3/MlyYh7och3YYRclB5256OvC0',
 '平台管理员', NULL, '13800000000', '中心校区', 'ADMIN', 'ACTIVE', 1, NOW(), DATE_SUB(NOW(), INTERVAL 60 DAY), NOW()),
(2, 'lin@campus.local', 'pbkdf2_sha256$120000$sMh7DYWqCeN9WlXKkb5eJg$fC4z2vIC1sI5QAxZw/tPFPgfLwc4er870TZcXjCdFLk',
 '林小满', NULL, '13811112222', '东校区', 'USER', 'ACTIVE', 1, DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_SUB(NOW(), INTERVAL 45 DAY), NOW()),
(3, 'chen@campus.local', 'pbkdf2_sha256$120000$sMh7DYWqCeN9WlXKkb5eJg$fC4z2vIC1sI5QAxZw/tPFPgfLwc4er870TZcXjCdFLk',
 '陈屿', NULL, '13922223333', '西校区', 'USER', 'ACTIVE', 1, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 40 DAY), NOW()),
(4, 'wang@campus.local', 'pbkdf2_sha256$120000$sMh7DYWqCeN9WlXKkb5eJg$fC4z2vIC1sI5QAxZw/tPFPgfLwc4er870TZcXjCdFLk',
 '王一鸣', NULL, '13733334444', '南校区', 'USER', 'ACTIVE', 1, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 30 DAY), NOW());

INSERT IGNORE INTO categories (id, name, icon, sort_order, status, created_at) VALUES
(1, '数码电子', '💻', 10, 'ENABLED', NOW()),
(2, '图书教材', '📚', 20, 'ENABLED', NOW()),
(3, '出行工具', '🚲', 30, 'ENABLED', NOW()),
(4, '生活用品', '🧺', 40, 'ENABLED', NOW()),
(5, '服饰鞋包', '👟', 50, 'ENABLED', NOW()),
(6, '运动户外', '🏸', 60, 'ENABLED', NOW()),
(7, '美妆个护', '🧴', 70, 'ENABLED', NOW()),
(8, '其他', '🎁', 80, 'ENABLED', NOW());

INSERT IGNORE INTO items
(id, user_id, category_id, title, description, price, original_price, condition_level, campus, location, cover_image,
 status, audit_status, audit_remark, view_count, favorite_count, created_at, updated_at)
VALUES
(1, 2, 2, '高等数学 第七版 上下册 九成新',
 '大一高数教材，同济第七版上下册，笔记很少，无缺页。\n赠送配套习题册和期末复习提纲，东校区图书馆门口自提。',
 25.00, 89.00, 'LIKE_NEW', '东校区', '图书馆正门口', '/assets/covers/book.svg',
 'ON_SALE', 'APPROVED', NULL, 186, 1, DATE_SUB(NOW(), INTERVAL 2 DAY), NOW()),

(2, 3, 1, 'iPad 第 9 代 64G 深空灰 带笔',
 '去年买的 iPad 9，64G WiFi 版，日常看网课和记笔记，电池健康 92%。\n附赠 Apple Pencil 一代和磁吸保护壳，西校区可当面验机。',
 1350.00, 2499.00, 'GOOD', '西校区', '一食堂门口', '/assets/covers/laptop.svg',
 'ON_SALE', 'APPROVED', NULL, 342, 2, DATE_SUB(NOW(), INTERVAL 1 DAY), NOW()),

(3, 4, 3, '捷安特 ATX 660 山地车 27 速',
 '毕业出，车况很好，变速顺滑，刹车灵敏，刚换过链条。\n送车锁和打气筒，南校区宿舍楼下看车。',
 680.00, 1599.00, 'GOOD', '南校区', '6 号宿舍楼楼下', '/assets/covers/bike.svg',
 'ON_SALE', 'APPROVED', NULL, 257, 1, DATE_SUB(NOW(), INTERVAL 3 DAY), NOW()),

(4, 2, 4, '宿舍小冰箱 48L 静音款',
 '一个人用刚刚好，冷藏冷冻都有，声音很小不影响睡觉。\n因为要搬寝室所以出，东校区自提，可帮忙搬到楼下。',
 220.00, 499.00, 'LIKE_NEW', '东校区', '3 号宿舍楼', '/assets/covers/daily.svg',
 'ON_SALE', 'APPROVED', NULL, 98, 1, DATE_SUB(NOW(), INTERVAL 4 DAY), NOW()),

(5, 3, 5, 'Nike Air Force 1 白色 42 码',
 '经典纯白 AF1，42 码，买来只穿过三四次，鞋底轻微磨损。\n已经清洗过，鞋盒还在，北校区篮球场附近交易。',
 320.00, 799.00, 'GOOD', '北校区', '篮球场东门', '/assets/covers/clothes.svg',
 'ON_SALE', 'APPROVED', NULL, 165, 0, DATE_SUB(NOW(), INTERVAL 2 DAY), NOW()),

(6, 4, 6, '尤尼克斯羽毛球拍 双拍套装',
 '入门双拍套装，含 6 个球和拍包，适合新手和体育课。\n拍线完好，握把胶刚换过，西校区羽毛球馆交易。',
 150.00, 360.00, 'LIKE_NEW', '西校区', '体育馆羽毛球馆', '/assets/covers/sports.svg',
 'ON_SALE', 'APPROVED', NULL, 74, 1, DATE_SUB(NOW(), INTERVAL 5 DAY), NOW()),

(7, 2, 7, '兰蔻小黑瓶精华 50ml 全新未拆',
 '专柜购买，全新未拆封，有购物小票。\n生日礼物重复了所以转出，支持专柜验货，东校区面交。',
 420.00, 760.00, 'NEW', '东校区', '东门奶茶店', '/assets/covers/beauty.svg',
 'ON_SALE', 'PENDING', NULL, 12, 0, NOW(), NOW()),

(8, 3, 1, '罗技 MX Master 3 无线鼠标',
 '办公神器，侧边滚轮很好用，无掉漆，配件齐全。\n已出，留个记录。',
 280.00, 699.00, 'GOOD', '南校区', '图书馆自习区', '/assets/covers/phone.svg',
 'SOLD', 'APPROVED', NULL, 421, 0, DATE_SUB(NOW(), INTERVAL 8 DAY), NOW()),

(9, 4, 2, '考研英语黄皮书 全套真题',
 '2010-2024 年英语一真题解析，做过部分年份，答案完整。\n送高频词汇手册，南校区自提。',
 45.00, 128.00, 'GOOD', '南校区', '教学楼 A 座', '/assets/covers/book.svg',
 'ON_SALE', 'APPROVED', NULL, 132, 0, DATE_SUB(NOW(), INTERVAL 6 DAY), NOW()),

(10, 2, 4, '小米台灯 Pro 护眼版',
 '无极调光，支持手机控制，用了一年多，功能正常。',
 89.00, 199.00, 'LIKE_NEW', '东校区', '宿舍楼下', '/assets/covers/daily.svg',
 'ON_SALE', 'REJECTED', '图片与描述不符，请补充实拍图后重新提交', 23, 0, DATE_SUB(NOW(), INTERVAL 1 DAY), NOW());

INSERT IGNORE INTO item_images (id, item_id, url, sort_order, created_at) VALUES
(1, 1, '/assets/covers/book.svg', 0, NOW()),
(2, 2, '/assets/covers/laptop.svg', 0, NOW()),
(3, 3, '/assets/covers/bike.svg', 0, NOW()),
(4, 7, '/assets/covers/beauty.svg', 0, NOW());

INSERT IGNORE INTO favorites (id, user_id, item_id, created_at) VALUES
(1, 2, 2, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 2, 3, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(3, 2, 6, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(4, 3, 1, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(5, 3, 4, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(6, 4, 2, NOW());

INSERT IGNORE INTO audit_logs (id, admin_id, action, target_type, target_id, detail, ip, created_at) VALUES
(1, 1, 'ITEM_AUDIT', 'ITEM', 1, '审核通过：高等数学 第七版 上下册 九成新', '127.0.0.1', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 1, 'ITEM_AUDIT', 'ITEM', 2, '审核通过：iPad 第 9 代 64G 深空灰 带笔', '127.0.0.1', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, 1, 'ITEM_AUDIT', 'ITEM', 10, '审核驳回：小米台灯 Pro 护眼版（图片与描述不符，请补充实拍图后重新提交）', '127.0.0.1', DATE_SUB(NOW(), INTERVAL 1 DAY));
