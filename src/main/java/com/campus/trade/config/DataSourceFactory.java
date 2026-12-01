package com.campus.trade.config;

import com.alibaba.druid.pool.DruidDataSource;

import javax.sql.DataSource;
import java.sql.SQLException;

/**
 * 基于 Druid 的连接池工厂。所有数据库参数均来自 AppConfig。
 */
public final class DataSourceFactory {

    private DataSourceFactory() {
    }

    public static DataSource create() throws SQLException {
        DruidDataSource ds = new DruidDataSource();
        ds.setDriverClassName(AppConfig.get("db.driver", "com.mysql.cj.jdbc.Driver"));
        ds.setUrl(AppConfig.getRequired("db.url"));
        ds.setUsername(AppConfig.getRequired("db.username"));
        ds.setPassword(AppConfig.get("db.password", ""));

        ds.setInitialSize(AppConfig.getInt("db.pool.initial-size", 2));
        ds.setMinIdle(AppConfig.getInt("db.pool.min-idle", 2));
        ds.setMaxActive(AppConfig.getInt("db.pool.max-active", 20));
        ds.setMaxWait(AppConfig.getLong("db.pool.max-wait-millis", 5000));
        ds.setValidationQuery("SELECT 1");
        ds.setTestWhileIdle(true);
        ds.setTestOnBorrow(false);
        ds.setPoolPreparedStatements(true);
        ds.setMaxPoolPreparedStatementPerConnectionSize(20);
        ds.setDefaultAutoCommit(true);
        ds.setName("campus-trade-pool");

        if (AppConfig.getBoolean("db.check-on-startup", true)) {
            ds.init();
        }
        return ds;
    }
}
