package com.campus.trade.service;

import com.campus.trade.config.AppConfig;
import com.campus.trade.config.Db;
import com.campus.trade.dao.AuditLogDao;
import com.campus.trade.dao.CategoryDao;
import com.campus.trade.dao.FavoriteDao;
import com.campus.trade.dao.ItemDao;
import com.campus.trade.dao.ItemImageDao;
import com.campus.trade.dao.UserDao;
import com.campus.trade.model.Category;
import com.campus.trade.model.Item;
import com.campus.trade.model.User;
import com.campus.trade.util.PasswordUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * 演示数据初始化（可通过 app.bootstrap.demo-data=true 开启）。
 *
 * <p>仅在 items 表为空时执行，幂等，不会覆盖真实数据。用于课堂演示与本地联调。</p>
 */
public class DemoDataService {

    private static final Logger LOG = Logger.getLogger(DemoDataService.class.getName());

    private final UserDao userDao = new UserDao();
    private final CategoryDao categoryDao = new CategoryDao();
    private final ItemDao itemDao = new ItemDao();
    private final ItemImageDao itemImageDao = new ItemImageDao();
    private final FavoriteDao favoriteDao = new FavoriteDao();
    private final AuditLogDao auditLogDao = new AuditLogDao();

    public void seed() {
        if (!AppConfig.getBoolean("app.bootstrap.demo-data", false)) {
            return;
        }
        Db.inTransaction(conn -> {
            if (itemDao.countAll(conn) > 0) {
                return null;
            }
            String demoHash = PasswordUtil.hash("123456");
            User lin = ensureUser(conn, "lin@campus.local", "林小满", "东校区", demoHash);
            User chen = ensureUser(conn, "chen@campus.local", "陈屿", "西校区", demoHash);
            User wang = ensureUser(conn, "wang@campus.local", "王一鸣", "南校区", demoHash);

            Map<String, Long> categories = new HashMap<>();
            List<Category> all = categoryDao.findAll(conn, false);
            for (Category category : all) {
                categories.put(category.getName(), category.getId());
            }

            LocalDateTime now = LocalDateTime.now();
            Long ipadId = createItem(conn, categories, lin, chen, wang, now,
                    new DemoItem("iPad 第 9 代 64G 深空灰 带笔",
                            "去年买的 iPad 9，64G WiFi 版，日常看网课和记笔记，电池健康 92%。\n"
                                    + "附赠 Apple Pencil 一代和磁吸保护壳，西校区可当面验机。",
                            "1350.00", "2499.00", "GOOD", "西校区", "一食堂门口",
                            "/assets/covers/laptop.svg", "数码电子", 1, "ON_SALE", "APPROVED", null, 342, 1));
            createItem(conn, categories, lin, chen, wang, now,
                    new DemoItem("高等数学 第七版 上下册 九成新",
                            "大一高数教材，同济第七版上下册，笔记很少，无缺页。\n"
                                    + "赠送配套习题册和期末复习提纲，东校区图书馆门口自提。",
                            "25.00", "89.00", "LIKE_NEW", "东校区", "图书馆正门口",
                            "/assets/covers/book.svg", "图书教材", 0, "ON_SALE", "APPROVED", null, 186, 2));
            Long bikeId = createItem(conn, categories, lin, chen, wang, now,
                    new DemoItem("捷安特 ATX 660 山地车 27 速",
                            "毕业出，车况很好，变速顺滑，刹车灵敏，刚换过链条。\n"
                                    + "送车锁和打气筒，南校区宿舍楼下看车。",
                            "680.00", "1599.00", "GOOD", "南校区", "6 号宿舍楼楼下",
                            "/assets/covers/bike.svg", "出行工具", 2, "ON_SALE", "APPROVED", null, 257, 3));
            createItem(conn, categories, lin, chen, wang, now,
                    new DemoItem("宿舍小冰箱 48L 静音款",
                            "一个人用刚刚好，冷藏冷冻都有，声音很小不影响睡觉。\n"
                                    + "因为要搬寝室所以出，东校区自提，可帮忙搬到楼下。",
                            "220.00", "499.00", "LIKE_NEW", "东校区", "3 号宿舍楼",
                            "/assets/covers/daily.svg", "生活用品", 0, "ON_SALE", "APPROVED", null, 98, 4));
            createItem(conn, categories, lin, chen, wang, now,
                    new DemoItem("Nike Air Force 1 白色 42 码",
                            "经典纯白 AF1，42 码，买来只穿过三四次，鞋底轻微磨损。\n"
                                    + "已经清洗过，鞋盒还在，北校区篮球场附近交易。",
                            "320.00", "799.00", "GOOD", "北校区", "篮球场东门",
                            "/assets/covers/clothes.svg", "服饰鞋包", 1, "ON_SALE", "APPROVED", null, 165, 2));
            createItem(conn, categories, lin, chen, wang, now,
                    new DemoItem("尤尼克斯羽毛球拍 双拍套装",
                            "入门双拍套装，含 6 个球和拍包，适合新手和体育课。\n"
                                    + "拍线完好，握把胶刚换过，西校区羽毛球馆交易。",
                            "150.00", "360.00", "LIKE_NEW", "西校区", "体育馆羽毛球馆",
                            "/assets/covers/sports.svg", "运动户外", 2, "ON_SALE", "APPROVED", null, 74, 5));
            createItem(conn, categories, lin, chen, wang, now,
                    new DemoItem("兰蔻小黑瓶精华 50ml 全新未拆",
                            "专柜购买，全新未拆封，有购物小票。\n"
                                    + "生日礼物重复了所以转出，支持专柜验货，东校区面交。",
                            "420.00", "760.00", "NEW", "东校区", "东门奶茶店",
                            "/assets/covers/beauty.svg", "美妆个护", 0, "ON_SALE", "PENDING", null, 12, 0));
            createItem(conn, categories, lin, chen, wang, now,
                    new DemoItem("罗技 MX Master 3 无线鼠标",
                            "办公神器，侧边滚轮很好用，无掉漆，配件齐全。\n已出，留个记录。",
                            "280.00", "699.00", "GOOD", "南校区", "图书馆自习区",
                            "/assets/covers/phone.svg", "数码电子", 1, "SOLD", "APPROVED", null, 421, 8));
            createItem(conn, categories, lin, chen, wang, now,
                    new DemoItem("考研英语黄皮书 全套真题",
                            "2010-2024 年英语一真题解析，做过部分年份，答案完整。\n"
                                    + "送高频词汇手册，南校区自提。",
                            "45.00", "128.00", "GOOD", "南校区", "教学楼 A 座",
                            "/assets/covers/book.svg", "图书教材", 2, "ON_SALE", "APPROVED", null, 132, 6));
            createItem(conn, categories, lin, chen, wang, now,
                    new DemoItem("小米台灯 Pro 护眼版",
                            "无极调光，支持手机控制，用了一年多，功能正常。",
                            "89.00", "199.00", "LIKE_NEW", "东校区", "宿舍楼下",
                            "/assets/covers/daily.svg", "生活用品", 0, "ON_SALE", "REJECTED",
                            "图片与描述不符，请补充实拍图后重新提交", 23, 1));

            // 收藏关系（不能收藏自己的物品）
            favoriteDao.insert(conn, lin.getId(), ipadId);
            favoriteDao.insert(conn, lin.getId(), bikeId);
            itemDao.refreshFavoriteCount(conn, ipadId);
            itemDao.refreshFavoriteCount(conn, bikeId);

            LOG.info("已初始化演示数据：3 个用户、10 件物品");
            return null;
        });
    }

    private Long createItem(Connection conn, Map<String, Long> categories, User lin, User chen,
                            User wang, LocalDateTime now, DemoItem demo) {
        User seller = switch (demo.sellerIndex()) {
            case 1 -> chen;
            case 2 -> wang;
            default -> lin;
        };
        Long categoryId = categories.get(demo.category());
        if (categoryId == null) {
            return null;
        }
        Item item = new Item();
        item.setUserId(seller.getId());
        item.setCategoryId(categoryId);
        item.setTitle(demo.title());
        item.setDescription(demo.description());
        item.setPrice(new BigDecimal(demo.price()));
        item.setOriginalPrice(new BigDecimal(demo.originalPrice()));
        item.setConditionLevel(demo.condition());
        item.setCampus(demo.campus());
        item.setLocation(demo.location());
        item.setCoverImage(demo.cover());
        item.setStatus(demo.status());
        item.setAuditStatus(demo.auditStatus());
        item.setAuditRemark(demo.remark());
        itemDao.insert(conn, item);
        itemImageDao.insert(conn, item.getId(), demo.cover(), 0);
        LocalDateTime createdAt = now.minusDays(demo.daysAgo());
        itemDao.updateDemoMeta(conn, item.getId(), demo.views(), createdAt);

        User admin = userDao.findByEmail(conn, "admin@campus.local");
        if (admin != null && !"PENDING".equals(demo.auditStatus())) {
            auditLogDao.insert(conn, admin.getId(), "ITEM_AUDIT", "ITEM", item.getId(),
                    ("APPROVED".equals(demo.auditStatus()) ? "审核通过：" : "审核驳回：") + demo.title()
                            + (demo.remark() == null ? "" : "（" + demo.remark() + "）"),
                    "127.0.0.1");
        }
        return item.getId();
    }

    private User ensureUser(Connection conn, String email, String nickname, String campus, String hash) {
        User existing = userDao.findByEmail(conn, email);
        if (existing != null) {
            return existing;
        }
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(hash);
        user.setNickname(nickname);
        user.setCampus(campus);
        user.setRole("USER");
        user.setStatus("ACTIVE");
        user.setEmailVerified(true);
        userDao.insert(conn, user);
        return user;
    }

    private record DemoItem(String title, String description, String price, String originalPrice,
                            String condition, String campus, String location, String cover,
                            String category, int sellerIndex, String status, String auditStatus,
                            String remark, int views, int daysAgo) {
    }
}
