package com.campus.trade.service;

import com.campus.trade.TestDatabase;
import com.campus.trade.TestFixtures;
import com.campus.trade.common.BusinessException;
import com.campus.trade.common.PageResult;
import com.campus.trade.dto.CategoryRequest;
import com.campus.trade.dto.DashboardStats;
import com.campus.trade.dto.ItemRequest;
import com.campus.trade.dto.UserQuery;
import com.campus.trade.model.AuditLog;
import com.campus.trade.model.Category;
import com.campus.trade.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminServiceTest {

    private AdminService adminService;
    private UserService userService;
    private CategoryService categoryService;
    private ItemService itemService;
    private User admin;
    private Category category;

    @BeforeEach
    void setUp() {
        TestDatabase.reset();
        adminService = new AdminService();
        userService = new UserService();
        categoryService = new CategoryService();
        itemService = new ItemService();
        admin = TestFixtures.user("admin@campus.local", "管理员", "ADMIN");
        category = TestFixtures.category("图书教材");
    }

    @Test
    void dashboardShouldAggregateCounts() {
        User seller = TestFixtures.user("seller@campus.local", "卖家", "USER");
        itemService.create(seller.getId(), new ItemRequest("高等数学教材 九成新",
                "这是一段足够长的物品描述，用于测试后台统计。", category.getId(), new BigDecimal("30.00"),
                null, "LIKE_NEW", "东校区", "图书馆", "/assets/covers/book.svg", List.of()));

        DashboardStats stats = adminService.dashboard();
        assertEquals(2, stats.userTotal(), "管理员 + 卖家");
        assertEquals(2, stats.userActive());
        assertEquals(1, stats.itemTotal());
        assertEquals(1, stats.itemPending());
        assertNotNull(stats.categoryStats());
        assertEquals(7, stats.trend().size());
    }

    @Test
    void userManagementShouldProtectSelfAndLastAdmin() {
        BusinessException self = assertThrows(BusinessException.class,
                () -> userService.updateStatus(admin.getId(), admin.getId(), "DISABLED", "127.0.0.1"));
        assertEquals(403, self.getStatus());

        BusinessException selfRole = assertThrows(BusinessException.class,
                () -> userService.updateRole(admin.getId(), admin.getId(), "USER", "127.0.0.1"));
        assertEquals(403, selfRole.getStatus());

        User target = TestFixtures.user("target@campus.local", "目标用户", "USER");
        User disabled = userService.updateStatus(admin.getId(), target.getId(), "DISABLED", "127.0.0.1");
        assertEquals("DISABLED", disabled.getStatus());

        PageResult<User> users = userService.search(new UserQuery("target", null, null, 1, 10));
        assertEquals(1, users.getTotal());
    }

    @Test
    void categoryCrudShouldValidateNameAndItems() {
        Category created = categoryService.create(admin.getId(),
                new CategoryRequest("运动户外", "🏸", 60, "ENABLED"), "127.0.0.1");
        assertNotNull(created.getId());

        BusinessException duplicate = assertThrows(BusinessException.class,
                () -> categoryService.create(admin.getId(),
                        new CategoryRequest("运动户外", "🏸", 60, "ENABLED"), "127.0.0.1"));
        assertEquals(409, duplicate.getStatus());

        User seller = TestFixtures.user("seller2@campus.local", "卖家二号", "USER");
        itemService.create(seller.getId(), new ItemRequest("尤尼克斯羽毛球拍",
                "这是一段足够长的物品描述，用于测试分类删除保护。", created.getId(),
                new BigDecimal("150.00"), null, "GOOD", "西校区", "体育馆",
                "/assets/covers/sports.svg", List.of()));

        BusinessException inUse = assertThrows(BusinessException.class,
                () -> categoryService.delete(admin.getId(), created.getId(), "127.0.0.1"));
        assertEquals(409, inUse.getStatus());

        Category updated = categoryService.update(admin.getId(), created.getId(),
                new CategoryRequest("运动器材", "🏸", 65, "DISABLED"), "127.0.0.1");
        assertEquals("运动器材", updated.getName());
        assertEquals("DISABLED", updated.getStatus());
    }

    @Test
    void adminActionsShouldWriteAuditLogs() {
        User target = TestFixtures.user("log@campus.local", "日志用户", "USER");
        userService.updateStatus(admin.getId(), target.getId(), "DISABLED", "127.0.0.1");
        userService.resetPassword(admin.getId(), target.getId(), "Reset123", "127.0.0.1");

        PageResult<AuditLog> logs = adminService.logs(null, 1, 20);
        assertTrue(logs.getTotal() >= 2);
        assertTrue(logs.getList().stream().anyMatch(log -> "USER_STATUS".equals(log.getAction())));
        assertTrue(logs.getList().stream().anyMatch(log -> "USER_PASSWORD".equals(log.getAction())));
    }
}
