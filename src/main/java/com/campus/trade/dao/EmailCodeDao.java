package com.campus.trade.dao;

import com.campus.trade.model.EmailCode;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * 邮箱验证码 JDBC 访问。
 */
public class EmailCodeDao extends BaseDao {

    public long insert(Connection conn, String email, String code, String purpose, LocalDateTime expiresAt) {
        return insert(conn,
                "INSERT INTO email_codes(email, code, purpose, expires_at, used, created_at) VALUES(?,?,?,?,0,?)",
                email, code, purpose, expiresAt, LocalDateTime.now());
    }

    public EmailCode findLatest(Connection conn, String email, String purpose) {
        return queryOne(conn, "SELECT id, email, code, purpose, expires_at, used, created_at FROM email_codes "
                        + "WHERE email = ? AND purpose = ? ORDER BY id DESC LIMIT 1",
                EmailCodeDao::map, email, purpose);
    }

    public void markUsed(Connection conn, long id) {
        update(conn, "UPDATE email_codes SET used = 1 WHERE id = ?", id);
    }

    public long countCreatedSince(Connection conn, String email, String purpose, LocalDateTime since) {
        return count(conn, "SELECT COUNT(*) FROM email_codes WHERE email = ? AND purpose = ? AND created_at >= ?",
                email, purpose, since);
    }

    private static EmailCode map(ResultSet rs) throws SQLException {
        EmailCode code = new EmailCode();
        code.setId(rs.getLong("id"));
        code.setEmail(rs.getString("email"));
        code.setCode(rs.getString("code"));
        code.setPurpose(rs.getString("purpose"));
        code.setExpiresAt(dateTime(rs, "expires_at"));
        code.setUsed(rs.getBoolean("used"));
        code.setCreatedAt(dateTime(rs, "created_at"));
        return code;
    }
}
