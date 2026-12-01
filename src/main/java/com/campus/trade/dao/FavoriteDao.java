package com.campus.trade.dao;

import com.campus.trade.model.Item;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 收藏表 JDBC 访问。
 */
public class FavoriteDao extends BaseDao {

    private static final String SELECT_FAVORITE_ITEMS = "SELECT i.id, i.user_id, i.category_id, i.title, "
            + "i.description, i.price, i.original_price, i.condition_level, i.campus, i.location, i.cover_image, "
            + "i.status, i.audit_status, i.audit_remark, i.view_count, i.favorite_count, i.created_at, i.updated_at, "
            + "u.nickname AS seller_nickname, u.avatar AS seller_avatar, c.name AS category_name "
            + "FROM favorites f JOIN items i ON i.id = f.item_id "
            + "JOIN users u ON u.id = i.user_id JOIN categories c ON c.id = i.category_id ";

    public boolean exists(Connection conn, long userId, long itemId) {
        return count(conn, "SELECT COUNT(*) FROM favorites WHERE user_id = ? AND item_id = ?",
                userId, itemId) > 0;
    }

    public boolean insert(Connection conn, long userId, long itemId) {
        if (exists(conn, userId, itemId)) {
            return false;
        }
        insert(conn, "INSERT INTO favorites(user_id, item_id, created_at) VALUES(?,?,?)",
                userId, itemId, LocalDateTime.now());
        return true;
    }

    public int delete(Connection conn, long userId, long itemId) {
        return update(conn, "DELETE FROM favorites WHERE user_id = ? AND item_id = ?", userId, itemId);
    }

    public Set<Long> findFavoritedItemIds(Connection conn, long userId, List<Long> itemIds) {
        Set<Long> result = new HashSet<>();
        if (itemIds == null || itemIds.isEmpty()) {
            return result;
        }
        StringBuilder sql = new StringBuilder("SELECT item_id FROM favorites WHERE user_id = ? AND item_id IN (");
        sql.append("?,".repeat(itemIds.size()));
        sql.setLength(sql.length() - 1);
        sql.append(")");
        List<Object> params = new ArrayList<>();
        params.add(userId);
        params.addAll(itemIds);
        return new HashSet<>(queryList(conn, sql.toString(), rs -> rs.getLong("item_id"), params.toArray()));
    }

    public List<Item> findItems(Connection conn, long userId, int page, int size) {
        List<Object> params = new ArrayList<>();
        params.add(userId);
        params.add(size);
        params.add((page - 1) * size);
        return queryList(conn, SELECT_FAVORITE_ITEMS + " WHERE f.user_id = ? "
                + "ORDER BY f.created_at DESC, f.id DESC LIMIT ? OFFSET ?", ItemDao::mapRow, params.toArray());
    }

    public long countByUser(Connection conn, long userId) {
        return count(conn, "SELECT COUNT(*) FROM favorites WHERE user_id = ?", userId);
    }

    public long countAll(Connection conn) {
        return count(conn, "SELECT COUNT(*) FROM favorites");
    }

    public long countByItem(Connection conn, long itemId) {
        return count(conn, "SELECT COUNT(*) FROM favorites WHERE item_id = ?", itemId);
    }
}
