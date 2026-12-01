package com.campus.trade.dao;

import com.campus.trade.model.AuditLog;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 后台操作日志 JDBC 访问。
 */
public class AuditLogDao extends BaseDao {

    public void insert(Connection conn, long adminId, String action, String targetType, Long targetId,
                       String detail, String ip) {
        insert(conn,
                "INSERT INTO audit_logs(admin_id, action, target_type, target_id, detail, ip, created_at) "
                        + "VALUES(?,?,?,?,?,?,?)",
                adminId, action, targetType, targetId, detail, ip, LocalDateTime.now());
    }

    public List<AuditLog> search(Connection conn, String action, int page, int size) {
        List<Object> params = new ArrayList<>();
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        if (action != null && !action.isBlank()) {
            where.append(" AND a.action = ?");
            params.add(action);
        }
        String sql = "SELECT a.id, a.admin_id, a.action, a.target_type, a.target_id, a.detail, a.ip, a.created_at, "
                + "u.nickname AS admin_nickname FROM audit_logs a LEFT JOIN users u ON u.id = a.admin_id"
                + where + " ORDER BY a.id DESC LIMIT ? OFFSET ?";
        params.add(size);
        params.add((page - 1) * size);
        return queryList(conn, sql, AuditLogDao::map, params.toArray());
    }

    public long countSearch(Connection conn, String action) {
        if (action == null || action.isBlank()) {
            return count(conn, "SELECT COUNT(*) FROM audit_logs");
        }
        return count(conn, "SELECT COUNT(*) FROM audit_logs WHERE action = ?", action);
    }

    private static AuditLog map(ResultSet rs) throws SQLException {
        AuditLog log = new AuditLog();
        log.setId(rs.getLong("id"));
        log.setAdminId(rs.getLong("admin_id"));
        log.setAdminNickname(rs.getString("admin_nickname"));
        log.setAction(rs.getString("action"));
        log.setTargetType(rs.getString("target_type"));
        log.setTargetId(nullableLong(rs, "target_id"));
        log.setDetail(rs.getString("detail"));
        log.setIp(rs.getString("ip"));
        log.setCreatedAt(dateTime(rs, "created_at"));
        return log;
    }
}
