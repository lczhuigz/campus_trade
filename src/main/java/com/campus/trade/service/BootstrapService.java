package com.campus.trade.service;

import com.campus.trade.config.AppConfig;
import com.campus.trade.config.Db;
import com.campus.trade.dao.CategoryDao;
import com.campus.trade.dao.UserDao;
import com.campus.trade.model.Category;
import com.campus.trade.model.User;
import com.campus.trade.util.PasswordUtil;

import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 启动初始化：幂等创建管理员账号与默认分类。
 */
public class BootstrapService {

    private static final Logger LOG = Logger.getLogger(BootstrapService.class.getName());

    private static final List<String[]> DEFAULT_CATEGORIES = List.of(
            new String[]{"数码电子", "💻"},
            new String[]{"图书教材", "📚"},
            new String[]{"出行工具", "🚲"},
            new String[]{"生活用品", "🧺"},
            new String[]{"服饰鞋包", "👟"},
            new String[]{"运动户外", "🏸"},
            new String[]{"美妆个护", "🧴"},
            new String[]{"其他", "🎁"}
    );

    private final UserDao userDao = new UserDao();
    private final CategoryDao categoryDao = new CategoryDao();

    public void run() {
        if (!AppConfig.getBoolean("app.bootstrap.enabled", true)) {
            return;
        }
        try {
            Db.inTransaction(conn -> {
                String adminEmail = AppConfig.get("app.bootstrap.admin-email", "admin@campus.local");
                if (userDao.findByEmail(conn, adminEmail) == null) {
                    User admin = new User();
                    admin.setEmail(adminEmail);
                    admin.setPasswordHash(PasswordUtil.hash(
                            AppConfig.get("app.bootstrap.admin-password", "Admin@123456")));
                    admin.setNickname(AppConfig.get("app.bootstrap.admin-nickname", "平台管理员"));
                    admin.setRole("ADMIN");
                    admin.setStatus("ACTIVE");
                    admin.setEmailVerified(true);
                    userDao.insert(conn, admin);
                    LOG.info("已初始化管理员账号: " + adminEmail);
                }
                if (AppConfig.getBoolean("app.bootstrap.default-categories", true)
                        && categoryDao.countAll(conn) == 0) {
                    int sort = 10;
                    for (String[] item : DEFAULT_CATEGORIES) {
                        Category category = new Category();
                        category.setName(item[0]);
                        category.setIcon(item[1]);
                        category.setSortOrder(sort);
                        category.setStatus("ENABLED");
                        categoryDao.insert(conn, category);
                        sort += 10;
                    }
                    LOG.info("已初始化 " + DEFAULT_CATEGORIES.size() + " 个默认分类");
                }
                return null;
            });
            new DemoDataService().seed();
        } catch (Exception e) {
            LOG.log(Level.WARNING, "启动初始化失败（数据库是否已启动？）：" + e.getMessage(), e);
        }
    }
}
