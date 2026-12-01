package com.campus.trade;

import com.campus.trade.config.Db;
import org.h2.jdbcx.JdbcDataSource;
import org.h2.tools.RunScript;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * 测试数据库：H2 内存库（MySQL 兼容模式），每次重置表结构与数据。
 */
public final class TestDatabase {

    private static JdbcDataSource dataSource;

    private TestDatabase() {
    }

    public static synchronized void reset() {
        if (dataSource == null) {
            dataSource = new JdbcDataSource();
            dataSource.setURL("jdbc:h2:mem:campus_trade_test;MODE=MySQL;DB_CLOSE_DELAY=-1;"
                    + "DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE");
            dataSource.setUser("sa");
            dataSource.setPassword("");
            Db.init(dataSource);
        }
        try (Connection conn = dataSource.getConnection()) {
            conn.createStatement().execute("DROP ALL OBJECTS");
            try (Reader reader = new InputStreamReader(
                    TestDatabase.class.getResourceAsStream("/schema-h2.sql"), StandardCharsets.UTF_8)) {
                RunScript.execute(conn, reader);
            }
        } catch (Exception e) {
            throw new IllegalStateException("初始化测试数据库失败", e);
        }
    }

    public static Connection connection() throws SQLException {
        return dataSource.getConnection();
    }
}
