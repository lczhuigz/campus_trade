package com.campus.trade.service;

import com.campus.trade.common.BusinessException;
import com.campus.trade.config.Db;
import com.campus.trade.dao.AuditLogDao;
import com.campus.trade.dao.CategoryDao;
import com.campus.trade.dto.CategoryRequest;
import com.campus.trade.model.Category;
import com.campus.trade.util.ValidateUtil;

import java.util.List;
import java.util.Set;

/**
 * 物品分类业务。
 */
public class CategoryService {

    private static final Set<String> STATUSES = Set.of("ENABLED", "DISABLED");

    private final CategoryDao categoryDao = new CategoryDao();
    private final AuditLogDao auditLogDao = new AuditLogDao();

    public List<Category> list(boolean onlyEnabled) {
        return Db.withConnection(conn -> categoryDao.findAllWithItemCount(conn, onlyEnabled));
    }

    public Category create(long adminId, CategoryRequest request, String ip) {
        String name = ValidateUtil.required(request.name(), "分类名称", 20);
        String icon = ValidateUtil.optional(request.icon(), "分类图标", 20);
        int sortOrder = request.sortOrder() == null ? 0 : request.sortOrder();
        if (sortOrder < 0 || sortOrder > 999) {
            throw BusinessException.badRequest("排序值需在 0-999 之间");
        }
        String status = request.status() == null || request.status().isBlank()
                ? "ENABLED" : ValidateUtil.oneOf(request.status(), STATUSES, "分类状态");

        return Db.inTransaction(conn -> {
            if (categoryDao.findByName(conn, name) != null) {
                throw BusinessException.conflict("分类名称已存在");
            }
            Category category = new Category();
            category.setName(name);
            category.setIcon(icon == null ? "📦" : icon);
            category.setSortOrder(sortOrder);
            category.setStatus(status);
            categoryDao.insert(conn, category);
            auditLogDao.insert(conn, adminId, "CATEGORY_CREATE", "CATEGORY", category.getId(),
                    "新增分类：" + name, ip);
            return category;
        });
    }

    public Category update(long adminId, long categoryId, CategoryRequest request, String ip) {
        String name = ValidateUtil.required(request.name(), "分类名称", 20);
        String icon = ValidateUtil.optional(request.icon(), "分类图标", 20);
        int sortOrder = request.sortOrder() == null ? 0 : request.sortOrder();
        if (sortOrder < 0 || sortOrder > 999) {
            throw BusinessException.badRequest("排序值需在 0-999 之间");
        }
        String status = request.status() == null || request.status().isBlank()
                ? "ENABLED" : ValidateUtil.oneOf(request.status(), STATUSES, "分类状态");

        return Db.inTransaction(conn -> {
            Category category = categoryDao.findById(conn, categoryId);
            if (category == null) {
                throw BusinessException.notFound("分类不存在");
            }
            Category sameName = categoryDao.findByName(conn, name);
            if (sameName != null && !sameName.getId().equals(categoryId)) {
                throw BusinessException.conflict("分类名称已存在");
            }
            category.setName(name);
            category.setIcon(icon == null ? "📦" : icon);
            category.setSortOrder(sortOrder);
            category.setStatus(status);
            categoryDao.update(conn, category);
            auditLogDao.insert(conn, adminId, "CATEGORY_UPDATE", "CATEGORY", categoryId,
                    "修改分类：" + name, ip);
            return category;
        });
    }

    public void delete(long adminId, long categoryId, String ip) {
        Db.inTransaction(conn -> {
            Category category = categoryDao.findById(conn, categoryId);
            if (category == null) {
                throw BusinessException.notFound("分类不存在");
            }
            if (categoryDao.countItems(conn, categoryId) > 0) {
                throw BusinessException.conflict("该分类下仍有物品，无法删除");
            }
            categoryDao.delete(conn, categoryId);
            auditLogDao.insert(conn, adminId, "CATEGORY_DELETE", "CATEGORY", categoryId,
                    "删除分类：" + category.getName(), ip);
            return null;
        });
    }
}
