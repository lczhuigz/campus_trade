package com.campus.trade.dao;

import com.campus.trade.model.Category;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 分类表 JDBC 访问。
 */
public class CategoryDao extends BaseDao {

    private static final String COLUMNS = "id, name, icon, sort_order, status, created_at";

    public List<Category> findAll(Connection conn, boolean onlyEnabled) {
        String sql = "SELECT " + COLUMNS + " FROM categories"
                + (onlyEnabled ? " WHERE status = 'ENABLED'" : "")
                + " ORDER BY sort_order ASC, id ASC";
        return queryList(conn, sql, CategoryDao::map);
    }

    public List<Category> findAllWithItemCount(Connection conn, boolean onlyEnabled) {
        String sql = "SELECT c.id, c.name, c.icon, c.sort_order, c.status, c.created_at, "
                + "(SELECT COUNT(*) FROM items i WHERE i.category_id = c.id AND i.audit_status = 'APPROVED' "
                + "AND i.status = 'ON_SALE') AS item_count "
                + "FROM categories c"
                + (onlyEnabled ? " WHERE c.status = 'ENABLED'" : "")
                + " ORDER BY c.sort_order ASC, c.id ASC";
        return queryList(conn, sql, rs -> {
            Category category = map(rs);
            category.setItemCount(rs.getLong("item_count"));
            return category;
        });
    }

    public Category findById(Connection conn, long id) {
        return queryOne(conn, "SELECT " + COLUMNS + " FROM categories WHERE id = ?", CategoryDao::map, id);
    }

    public Category findByName(Connection conn, String name) {
        return queryOne(conn, "SELECT " + COLUMNS + " FROM categories WHERE name = ?", CategoryDao::map, name);
    }

    public long insert(Connection conn, Category category) {
        LocalDateTime now = LocalDateTime.now();
        long id = insert(conn,
                "INSERT INTO categories(name, icon, sort_order, status, created_at) VALUES(?,?,?,?,?)",
                category.getName(), category.getIcon(), category.getSortOrder(), category.getStatus(), now);
        category.setId(id);
        category.setCreatedAt(now);
        return id;
    }

    public void update(Connection conn, Category category) {
        update(conn, "UPDATE categories SET name=?, icon=?, sort_order=?, status=? WHERE id=?",
                category.getName(), category.getIcon(), category.getSortOrder(), category.getStatus(),
                category.getId());
    }

    public void delete(Connection conn, long id) {
        update(conn, "DELETE FROM categories WHERE id = ?", id);
    }

    public long countItems(Connection conn, long categoryId) {
        return count(conn, "SELECT COUNT(*) FROM items WHERE category_id = ?", categoryId);
    }

    public long countAll(Connection conn) {
        return count(conn, "SELECT COUNT(*) FROM categories");
    }

    private static Category map(ResultSet rs) throws SQLException {
        Category category = new Category();
        category.setId(rs.getLong("id"));
        category.setName(rs.getString("name"));
        category.setIcon(rs.getString("icon"));
        category.setSortOrder(rs.getInt("sort_order"));
        category.setStatus(rs.getString("status"));
        category.setCreatedAt(dateTime(rs, "created_at"));
        return category;
    }
}
