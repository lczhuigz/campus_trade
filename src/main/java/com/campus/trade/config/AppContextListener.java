package com.campus.trade.config;

import com.campus.trade.service.BootstrapService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 应用生命周期监听器：初始化连接池、执行幂等初始化、关闭连接池。
 */
@WebListener
public class AppContextListener implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(AppContextListener.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent event) {
        try {
            Db.init(DataSourceFactory.create());
            LOG.info("数据库连接池初始化完成, url=" + AppConfig.get("db.url"));
            new BootstrapService().run();
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "应用初始化失败，请检查数据库配置与 MySQL 服务: " + e.getMessage(), e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        Db.close();
        LOG.info("数据库连接池已关闭");
    }
}
