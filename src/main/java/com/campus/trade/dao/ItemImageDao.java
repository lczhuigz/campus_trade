package com.campus.trade.dao;

import com.campus.trade.model.ItemImage;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 物品附图 JDBC 访问。
 */
public class ItemImageDao extends BaseDao {

    public List<ItemImage> findByItemId(Connection conn, long itemId) {
        return queryList(conn,
                "SELECT id, item_id, url, sort_order, created_at FROM item_images "
                        + "WHERE item_id = ? ORDER BY sort_order ASC, id ASC",
                ItemImageDao::map, itemId);
    }

    public void insert(Connection conn, long itemId, String url, int sortOrder) {
        insert(conn,
                "INSERT INTO item_images(item_id, url, sort_order, created_at) VALUES(?,?,?,?)",
                itemId, url, sortOrder, LocalDateTime.now());
    }

    public void deleteByItemId(Connection conn, long itemId) {
        update(conn, "DELETE FROM item_images WHERE item_id = ?", itemId);
    }

    public long countByItemId(Connection conn, long itemId) {
        return count(conn, "SELECT COUNT(*) FROM item_images WHERE item_id = ?", itemId);
    }

    private static ItemImage map(ResultSet rs) throws SQLException {
        ItemImage image = new ItemImage();
        image.setId(rs.getLong("id"));
        image.setItemId(rs.getLong("item_id"));
        image.setUrl(rs.getString("url"));
        image.setSortOrder(rs.getInt("sort_order"));
        image.setCreatedAt(dateTime(rs, "created_at"));
        return image;
    }
}
