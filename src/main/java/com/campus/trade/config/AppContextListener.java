package com.campus.trade.config;

import com.campus.trade.service.BootstrapService;
import com.campus.trade.util.UploadUtil;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
        prepareUploadDir();
        try {
            Db.init(DataSourceFactory.create());
            LOG.info("数据库连接池初始化完成, url=" + AppConfig.get("db.url"));
            new BootstrapService().run();
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "应用初始化失败，请检查数据库配置与 MySQL 服务: " + e.getMessage(), e);
        }
    }

    /**
     * 启动时创建并打印上传目录，避免"上传成功但访问 404"的问题被静默掩盖。
     * 目录不可写时只告警，不阻断启动。
     */
    private void prepareUploadDir() {
        Path root = UploadUtil.root();
        LOG.info("上传目录: " + root);
        try {
            Files.createDirectories(root);
            if (!Files.isWritable(root)) {
                LOG.warning("上传目录不可写，图片将无法保存: " + root);
            }
        } catch (IOException e) {
            LOG.log(Level.WARNING, "上传目录创建失败: " + root, e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        Db.close();
        LOG.info("数据库连接池已关闭");
    }
}
