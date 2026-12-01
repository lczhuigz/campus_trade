package com.campus.trade.dao;

import com.campus.trade.dto.ItemQuery;
import com.campus.trade.model.Item;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 物品表 JDBC 访问，包含动态条件搜索、分页与统计 SQL。
 */
public class ItemDao extends BaseDao {

    public static final String SELECT = "SELECT i.id, i.user_id, i.category_id, i.title, i.description, i.price, "
            + "i.original_price, i.condition_level, i.campus, i.location, i.cover_image, i.status, i.audit_status, "
            + "i.audit_remark, i.view_count, i.favorite_count, i.created_at, i.updated_at, "
            + "u.nickname AS seller_nickname, u.avatar AS seller_avatar, c.name AS category_name "
            + "FROM items i JOIN users u ON u.id = i.user_id JOIN categories c ON c.id = i.category_id";

    public List<Item> search(Connection conn, ItemQuery query, boolean publicOnly, int page, int size) {
        List<Object> params = new ArrayList<>();
        String where = buildWhere(query, publicOnly, params);
        String sql = SELECT + where + " ORDER BY " + orderBy(query) + " LIMIT ? OFFSET ?";
        params.add(size);
        params.add((page - 1) * size);
        return queryList(conn, sql, ItemDao::mapRow, params.toArray());
    }

    public long countSearch(Connection conn, ItemQuery query, boolean publicOnly) {
        List<Object> params = new ArrayList<>();
        String where = buildWhere(query, publicOnly, params);
        String sql = "SELECT COUNT(*) FROM items i JOIN users u ON u.id = i.user_id "
                + "JOIN categories c ON c.id = i.category_id" + where;
        return count(conn, sql, params.toArray());
    }

    private String buildWhere(ItemQuery query, boolean publicOnly, List<Object> params) {
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        if (publicOnly) {
            where.append(" AND i.audit_status = 'APPROVED' AND i.status = 'ON_SALE'");
        }
        if (query == null) {
            return where.toString();
        }
        if (query.keyword() != null && !query.keyword().isBlank()) {
            where.append(" AND (i.title LIKE ? OR i.description LIKE ?)");
            String like = "%" + query.keyword().trim() + "%";
            params.add(like);
            params.add(like);
        }
        if (query.categoryId() != null && query.categoryId() > 0) {
            where.append(" AND i.category_id = ?");
            params.add(query.categoryId());
        }
        if (query.minPrice() != null) {
            where.append(" AND i.price >= ?");
            params.add(query.minPrice());
        }
        if (query.maxPrice() != null) {
            where.append(" AND i.price <= ?");
            params.add(query.maxPrice());
        }
        if (query.condition() != null && !query.condition().isBlank()) {
            where.append(" AND i.condition_level = ?");
            params.add(query.condition());
        }
        if (query.campus() != null && !query.campus().isBlank()) {
            where.append(" AND i.campus LIKE ?");
            params.add("%" + query.campus().trim() + "%");
        }
        if (query.status() != null && !query.status().isBlank()) {
            where.append(" AND i.status = ?");
            params.add(query.status());
        }
        if (query.auditStatus() != null && !query.auditStatus().isBlank()) {
            where.append(" AND i.audit_status = ?");
            params.add(query.auditStatus());
        }
        if (query.userId() != null && query.userId() > 0) {
            where.append(" AND i.user_id = ?");
            params.add(query.userId());
        }
        return where.toString();
    }

    private String orderBy(ItemQuery query) {
        String sort = query == null || query.sort() == null ? "latest" : query.sort();
        return switch (sort) {
            case "price_asc" -> "i.price ASC, i.id DESC";
            case "price_desc" -> "i.price DESC, i.id DESC";
            case "popular" -> "i.view_count DESC, i.favorite_count DESC, i.id DESC";
            default -> "i.created_at DESC, i.id DESC";
        };
    }

    public Item findById(Connection conn, long id) {
        return queryOne(conn, SELECT + " WHERE i.id = ?", ItemDao::mapRow, id);
    }

    public long insert(Connection conn, Item item) {
        LocalDateTime now = LocalDateTime.now();
        long id = insert(conn,
                "INSERT INTO items(user_id, category_id, title, description, price, original_price, condition_level, "
                        + "campus, location, cover_image, status, audit_status, audit_remark, view_count, favorite_count, "
                        + "created_at, updated_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,0,0,?,?)",
                item.getUserId(), item.getCategoryId(), item.getTitle(), item.getDescription(), item.getPrice(),
                item.getOriginalPrice(), item.getConditionLevel(), item.getCampus(), item.getLocation(),
                item.getCoverImage(), item.getStatus(), item.getAuditStatus(), item.getAuditRemark(), now, now);
        item.setId(id);
        item.setCreatedAt(now);
        item.setUpdatedAt(now);
        return id;
    }

    public void update(Connection conn, Item item) {
        update(conn,
                "UPDATE items SET title=?, description=?, category_id=?, price=?, original_price=?, condition_level=?, "
                        + "campus=?, location=?, cover_image=?, audit_status='PENDING', audit_remark=NULL, updated_at=? "
                        + "WHERE id=?",
                item.getTitle(), item.getDescription(), item.getCategoryId(), item.getPrice(),
                item.getOriginalPrice(), item.getConditionLevel(), item.getCampus(), item.getLocation(),
                item.getCoverImage(), LocalDateTime.now(), item.getId());
    }

    public void updateStatus(Connection conn, long id, String status) {
        update(conn, "UPDATE items SET status=?, updated_at=? WHERE id=?",
                status, LocalDateTime.now(), id);
    }

    public void updateAudit(Connection conn, long id, String auditStatus, String remark) {
        update(conn, "UPDATE items SET audit_status=?, audit_remark=?, updated_at=? WHERE id=?",
                auditStatus, remark, LocalDateTime.now(), id);
    }

    public void incrementView(Connection conn, long id) {
        update(conn, "UPDATE items SET view_count = view_count + 1 WHERE id = ?", id);
    }

    public void refreshFavoriteCount(Connection conn, long id) {
        update(conn, "UPDATE items SET favorite_count = "
                + "(SELECT COUNT(*) FROM favorites f WHERE f.item_id = ?) WHERE id = ?", id, id);
    }

    public void delete(Connection conn, long id) {
        update(conn, "DELETE FROM items WHERE id = ?", id);
    }

    public long countAll(Connection conn) {
        return count(conn, "SELECT COUNT(*) FROM items");
    }

    public long countByStatus(Connection conn, String status) {
        return count(conn, "SELECT COUNT(*) FROM items WHERE status = ?", status);
    }

    public long countOnline(Connection conn) {
        return count(conn, "SELECT COUNT(*) FROM items WHERE status = 'ON_SALE' AND audit_status = 'APPROVED'");
    }

    public long countByAudit(Connection conn, String auditStatus) {
        return count(conn, "SELECT COUNT(*) FROM items WHERE audit_status = ?", auditStatus);
    }

    public long countCreatedSince(Connection conn, LocalDateTime since) {
        return count(conn, "SELECT COUNT(*) FROM items WHERE created_at >= ?", since);
    }

    public long countByUser(Connection conn, long userId) {
        return count(conn, "SELECT COUNT(*) FROM items WHERE user_id = ?", userId);
    }

    /**
     * 演示数据初始化专用：回填浏览量并调整发布时间，让后台趋势图有数据。
     */
    public void updateDemoMeta(Connection conn, long id, int viewCount, LocalDateTime createdAt) {
        update(conn, "UPDATE items SET view_count=?, created_at=?, updated_at=? WHERE id=?",
                viewCount, createdAt, createdAt, id);
    }

    public List<com.campus.trade.dto.NameCount> categoryStats(Connection conn, int limit) {
        return queryList(conn,
                "SELECT c.name AS name, COUNT(i.id) AS cnt FROM categories c "
                        + "LEFT JOIN items i ON i.category_id = c.id "
                        + "GROUP BY c.id, c.name, c.sort_order ORDER BY cnt DESC, c.sort_order ASC LIMIT ?",
                rs -> new com.campus.trade.dto.NameCount(rs.getString("name"), rs.getLong("cnt")),
                limit);
    }

    public java.util.Map<String, Long> dailyCreatedSince(Connection conn, LocalDateTime since) {
        List<java.util.Map.Entry<String, Long>> rows = queryList(conn,
                "SELECT DATE(created_at) AS d, COUNT(*) AS cnt FROM items WHERE created_at >= ? "
                        + "GROUP BY DATE(created_at) ORDER BY d ASC",
                rs -> java.util.Map.entry(rs.getDate("d").toLocalDate().toString(), rs.getLong("cnt")),
                since);
        java.util.Map<String, Long> result = new java.util.HashMap<>();
        for (java.util.Map.Entry<String, Long> row : rows) {
            result.put(row.getKey(), row.getValue());
        }
        return result;
    }

    public static Item mapRow(ResultSet rs) throws SQLException {
        Item item = new Item();
        item.setId(rs.getLong("id"));
        item.setUserId(rs.getLong("user_id"));
        item.setCategoryId(rs.getLong("category_id"));
        item.setTitle(rs.getString("title"));
        item.setDescription(rs.getString("description"));
        item.setPrice(rs.getBigDecimal("price"));
        item.setOriginalPrice(rs.getBigDecimal("original_price"));
        item.setConditionLevel(rs.getString("condition_level"));
        item.setCampus(rs.getString("campus"));
        item.setLocation(rs.getString("location"));
        item.setCoverImage(rs.getString("cover_image"));
        item.setStatus(rs.getString("status"));
        item.setAuditStatus(rs.getString("audit_status"));
        item.setAuditRemark(rs.getString("audit_remark"));
        item.setViewCount(rs.getInt("view_count"));
        item.setFavoriteCount(rs.getInt("favorite_count"));
        item.setCreatedAt(dateTime(rs, "created_at"));
        item.setUpdatedAt(dateTime(rs, "updated_at"));
        item.setSellerNickname(rs.getString("seller_nickname"));
        item.setSellerAvatar(rs.getString("seller_avatar"));
        item.setCategoryName(rs.getString("category_name"));
        item.setFavorited(false);
        return item;
    }
}
