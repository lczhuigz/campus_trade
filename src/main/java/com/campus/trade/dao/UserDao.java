package com.campus.trade.dao;

import com.campus.trade.dto.UserQuery;
import com.campus.trade.model.User;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 用户表 JDBC 访问。
 */
public class UserDao extends BaseDao {

    private static final String COLUMNS = "id, email, password_hash, nickname, avatar, phone, campus, role, status, "
            + "email_verified, last_login_at, created_at, updated_at";

    public User findById(Connection conn, long id) {
        return queryOne(conn, "SELECT " + COLUMNS + " FROM users WHERE id = ?", UserDao::map, id);
    }

    public User findByEmail(Connection conn, String email) {
        return queryOne(conn, "SELECT " + COLUMNS + " FROM users WHERE email = ?", UserDao::map, email);
    }

    public boolean existsByEmail(Connection conn, String email) {
        return count(conn, "SELECT COUNT(*) FROM users WHERE email = ?", email) > 0;
    }

    public long insert(Connection conn, User user) {
        LocalDateTime now = LocalDateTime.now();
        long id = insert(conn,
                "INSERT INTO users(email, password_hash, nickname, avatar, phone, campus, role, status, "
                        + "email_verified, last_login_at, created_at, updated_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
                user.getEmail(), user.getPasswordHash(), user.getNickname(), user.getAvatar(), user.getPhone(),
                user.getCampus(), user.getRole(), user.getStatus(), user.getEmailVerified(),
                user.getLastLoginAt(), now, now);
        user.setId(id);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        return id;
    }

    public void updateProfile(Connection conn, long id, String nickname, String phone, String campus, String avatar) {
        update(conn, "UPDATE users SET nickname=?, phone=?, campus=?, avatar=?, updated_at=? WHERE id=?",
                nickname, phone, campus, avatar, LocalDateTime.now(), id);
    }

    public void updatePassword(Connection conn, long id, String passwordHash) {
        update(conn, "UPDATE users SET password_hash=?, updated_at=? WHERE id=?",
                passwordHash, LocalDateTime.now(), id);
    }

    public void updateLastLogin(Connection conn, long id) {
        update(conn, "UPDATE users SET last_login_at=? WHERE id=?", LocalDateTime.now(), id);
    }

    public void updateStatus(Connection conn, long id, String status) {
        update(conn, "UPDATE users SET status=?, updated_at=? WHERE id=?",
                status, LocalDateTime.now(), id);
    }

    public void updateRole(Connection conn, long id, String role) {
        update(conn, "UPDATE users SET role=?, updated_at=? WHERE id=?",
                role, LocalDateTime.now(), id);
    }

    public List<User> search(Connection conn, UserQuery query, int page, int size) {
        List<Object> params = new ArrayList<>();
        String where = buildWhere(query, params);
        String sql = "SELECT " + COLUMNS + " FROM users" + where
                + " ORDER BY id DESC LIMIT ? OFFSET ?";
        params.add(size);
        params.add((page - 1) * size);
        return queryList(conn, sql, UserDao::map, params.toArray());
    }

    public long countSearch(Connection conn, UserQuery query) {
        List<Object> params = new ArrayList<>();
        String where = buildWhere(query, params);
        return count(conn, "SELECT COUNT(*) FROM users" + where, params.toArray());
    }

    private String buildWhere(UserQuery query, List<Object> params) {
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        if (query != null) {
            if (query.keyword() != null && !query.keyword().isBlank()) {
                where.append(" AND (email LIKE ? OR nickname LIKE ? OR phone LIKE ?)");
                String like = "%" + query.keyword().trim() + "%";
                params.add(like);
                params.add(like);
                params.add(like);
            }
            if (query.status() != null && !query.status().isBlank()) {
                where.append(" AND status = ?");
                params.add(query.status());
            }
            if (query.role() != null && !query.role().isBlank()) {
                where.append(" AND role = ?");
                params.add(query.role());
            }
        }
        return where.toString();
    }

    public long countAll(Connection conn) {
        return count(conn, "SELECT COUNT(*) FROM users");
    }

    public long countByStatus(Connection conn, String status) {
        return count(conn, "SELECT COUNT(*) FROM users WHERE status = ?", status);
    }

    public long countCreatedSince(Connection conn, LocalDateTime since) {
        return count(conn, "SELECT COUNT(*) FROM users WHERE created_at >= ?", since);
    }

    public long countAdmins(Connection conn) {
        return count(conn, "SELECT COUNT(*) FROM users WHERE role = 'ADMIN' AND status = 'ACTIVE'");
    }

    public java.util.Map<String, Long> dailyCreatedSince(Connection conn, LocalDateTime since) {
        List<java.util.Map.Entry<String, Long>> rows = queryList(conn,
                "SELECT DATE(created_at) AS d, COUNT(*) AS cnt FROM users WHERE created_at >= ? "
                        + "GROUP BY DATE(created_at) ORDER BY d ASC",
                rs -> java.util.Map.entry(rs.getDate("d").toLocalDate().toString(), rs.getLong("cnt")),
                since);
        java.util.Map<String, Long> result = new java.util.HashMap<>();
        for (java.util.Map.Entry<String, Long> row : rows) {
            result.put(row.getKey(), row.getValue());
        }
        return result;
    }

    private static User map(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setNickname(rs.getString("nickname"));
        user.setAvatar(rs.getString("avatar"));
        user.setPhone(rs.getString("phone"));
        user.setCampus(rs.getString("campus"));
        user.setRole(rs.getString("role"));
        user.setStatus(rs.getString("status"));
        user.setEmailVerified(rs.getBoolean("email_verified"));
        user.setLastLoginAt(dateTime(rs, "last_login_at"));
        user.setCreatedAt(dateTime(rs, "created_at"));
        user.setUpdatedAt(dateTime(rs, "updated_at"));
        return user;
    }
}
