package com.campus.trade.config;

import com.alibaba.druid.pool.DruidDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * 轻量数据库访问入口：持有全局 DataSource，统一连接获取与事务模板。
 *
 * <p>DAO 层方法显式接收 Connection，Service 通过 {@link #inTransaction} 控制事务边界，
 * 这样既保留了原生 JDBC 的可见性，也方便测试时注入 H2 数据源。</p>
 */
public final class Db {

    private static volatile DataSource dataSource;

    private Db() {
    }

    public static synchronized void init(DataSource ds) {
        if (dataSource instanceof DruidDataSource old) {
            old.close();
        }
        dataSource = ds;
    }

    public static DataSource dataSource() {
        DataSource ds = dataSource;
        if (ds == null) {
            throw new IllegalStateException("数据源尚未初始化");
        }
        return ds;
    }

    public static Connection getConnection() {
        try {
            return dataSource().getConnection();
        } catch (SQLException e) {
            throw new DataAccessException("获取数据库连接失败: " + e.getMessage(), e);
        }
    }

    /**
     * 在不开启事务的情况下执行一段数据库工作，连接自动关闭。
     */
    public static <T> T withConnection(SqlFunction<T> work) {
        try (Connection conn = getConnection()) {
            return work.apply(conn);
        } catch (SQLException e) {
            throw new DataAccessException("数据库操作失败: " + e.getMessage(), e);
        }
    }

    /**
     * 在单个事务中执行工作单元，出现任何异常自动回滚。
     */
    public static <T> T inTransaction(SqlFunction<T> work) {
        try (Connection conn = getConnection()) {
            boolean oldAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = work.apply(conn);
                conn.commit();
                return result;
            } catch (RuntimeException | SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            } finally {
                conn.setAutoCommit(oldAutoCommit);
            }
        } catch (SQLException e) {
            throw new DataAccessException("数据库事务执行失败: " + e.getMessage(), e);
        }
    }

    public static synchronized void close() {
        if (dataSource instanceof DruidDataSource druid) {
            druid.close();
        }
        dataSource = null;
    }

    @FunctionalInterface
    public interface SqlFunction<T> {
        T apply(Connection conn) throws SQLException;
    }
}
