package com.campus.trade;

import com.campus.trade.config.Db;
import com.campus.trade.dao.CategoryDao;
import com.campus.trade.dao.UserDao;
import com.campus.trade.model.Category;
import com.campus.trade.model.User;
import com.campus.trade.util.PasswordUtil;

/**
 * 测试数据构造器。
 */
public final class TestFixtures {

    private TestFixtures() {
    }

    public static User user(String email, String nickname, String role) {
        return Db.inTransaction(conn -> {
            User user = new User();
            user.setEmail(email);
            user.setPasswordHash(PasswordUtil.hash("123456"));
            user.setNickname(nickname);
            user.setCampus("东校区");
            user.setRole(role);
            user.setStatus("ACTIVE");
            user.setEmailVerified(true);
            new UserDao().insert(conn, user);
            return user;
        });
    }

    public static Category category(String name) {
        return Db.inTransaction(conn -> {
            Category category = new Category();
            category.setName(name);
            category.setIcon("📦");
            category.setSortOrder(10);
            category.setStatus("ENABLED");
            new CategoryDao().insert(conn, category);
            return category;
        });
    }
}
