package com.campus.trade.dao;

import com.campus.trade.config.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC 基础 DAO：封装 PreparedStatement 参数绑定、结果集映射与异常转换。
 * 所有方法显式接收 Connection，事务由 Service 层统一控制。
 */
public abstract class BaseDao {

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    protected <T> List<T> queryList(Connection conn, String sql, RowMapper<T> mapper, Object... params) {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapper.map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new DataAccessException("SQL 查询失败: " + e.getMessage(), e);
        }
    }

    protected <T> T queryOne(Connection conn, String sql, RowMapper<T> mapper, Object... params) {
        List<T> list = queryList(conn, sql, mapper, params);
        return list.isEmpty() ? null : list.get(0);
    }

    protected long count(Connection conn, String sql, Object... params) {
        Long value = queryOne(conn, sql, rs -> rs.getLong(1), params);
        return value == null ? 0L : value;
    }

    protected int update(Connection conn, String sql, Object... params) {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("SQL 更新失败: " + e.getMessage(), e);
        }
    }

    protected long insert(Connection conn, String sql, Object... params) {
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            throw new DataAccessException("插入成功但未获取到主键");
        } catch (SQLException e) {
            throw new DataAccessException("SQL 插入失败: " + e.getMessage(), e);
        }
    }

    private void bind(PreparedStatement ps, Object... params) throws SQLException {
        if (params == null) {
            return;
        }
        for (int i = 0; i < params.length; i++) {
            Object value = params[i];
            if (value instanceof LocalDateTime time) {
                ps.setTimestamp(i + 1, Timestamp.valueOf(time));
            } else {
                ps.setObject(i + 1, value);
            }
        }
    }

    protected static LocalDateTime dateTime(ResultSet rs, String column) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(column);
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }

    protected static boolean bool(ResultSet rs, String column) throws SQLException {
        return rs.getBoolean(column);
    }

    protected static Long nullableLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    protected static Integer nullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }
}
